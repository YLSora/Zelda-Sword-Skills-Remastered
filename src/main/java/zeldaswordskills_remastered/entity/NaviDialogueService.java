package zeldaswordskills_remastered.entity;

import net.minecraft.advancements.Advancement;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import zeldaswordskills_remastered.registry.ZSSRegistries;

import javax.annotation.Nullable;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Drives Navi's companion dialogue with two decoupled tracks:
 * <ul>
 *     <li><b>Advancement reactions</b>: when the owner earns a Minecraft or ZSSRe advancement
 *     while Navi is nearby, queues a delayed line (~5 seconds), coalescing bursts to the last
 *     earned advancement and rate-limiting broadcasts to at most once every 20 seconds.</li>
 *     <li><b>Independent idle chat</b>: when the owner crouches and interacts empty-handed with
 *     Navi, randomly picks from the decoupled 200-line idle pool (MC trivia, ZSS knowledge,
 *     daily/adventure banter, and stage-appropriate progress/next-step hints).</li>
 * </ul>
 */
public final class NaviDialogueService {
    public static final long ADVANCEMENT_DELAY_TICKS = 20L * 5L;
    public static final long MESSAGE_COOLDOWN_TICKS = 20L * 20L;
    public static final double NEARBY_DISTANCE_SQR = 32.0D * 32.0D;

    private static final String CHINESE_PATH = "/data/zeldaswordskills_remastered/navi_dialogue.md";
    private static final String ENGLISH_PATH = "/data/zeldaswordskills_remastered/navi_dialogue_en_us.md";

    private static final Set<ResourceLocation> MID_STAGE_MILESTONES = Set.of(
            ResourceLocation.fromNamespaceAndPath("minecraft", "story/smelt_iron"),
            ResourceLocation.fromNamespaceAndPath("minecraft", "story/mine_diamond"),
            ResourceLocation.fromNamespaceAndPath("minecraft", "story/enter_the_nether"),
            ResourceLocation.fromNamespaceAndPath("minecraft", "nether/root"),
            ResourceLocation.fromNamespaceAndPath("zeldaswordskills_remastered", "skill.basic"),
            ResourceLocation.fromNamespaceAndPath("zeldaswordskills_remastered", "bombs_away")
    );
    private static final Set<ResourceLocation> LATE_STAGE_MILESTONES = Set.of(
            ResourceLocation.fromNamespaceAndPath("minecraft", "story/enter_the_nether"),
            ResourceLocation.fromNamespaceAndPath("minecraft", "nether/root"),
            ResourceLocation.fromNamespaceAndPath("minecraft", "story/enter_the_end"),
            ResourceLocation.fromNamespaceAndPath("minecraft", "end/root"),
            ResourceLocation.fromNamespaceAndPath("zeldaswordskills_remastered", "boss_battle"),
            ResourceLocation.fromNamespaceAndPath("zeldaswordskills_remastered", "sword.master")
    );
    private static final Set<ResourceLocation> MASTER_STAGE_MILESTONES = Set.of(
            ResourceLocation.fromNamespaceAndPath("minecraft", "end/kill_dragon"),
            ResourceLocation.fromNamespaceAndPath("zeldaswordskills_remastered", "temple.end"),
            ResourceLocation.fromNamespaceAndPath("zeldaswordskills_remastered", "sword.true")
    );
    private static final Set<ResourceLocation> ALL_STAGE_MILESTONES = union(
            MID_STAGE_MILESTONES, LATE_STAGE_MILESTONES, MASTER_STAGE_MILESTONES);

    private static final Map<UUID, PlayerDialogueState> STATES = new HashMap<>();

    private NaviDialogueService() {
    }

    public static void onAdvancementEarned(ServerPlayer player, @Nullable Advancement advancement) {
        if (advancement == null) return;
        onAdvancementEarned(player, advancement.getId());
    }

    public static void onAdvancementEarned(ServerPlayer player, ResourceLocation advancementId) {
        if (advancementId == null || !Dialogues.CHINESE.containsAchievement(advancementId)) return;
        if (!isNaviPresentForEarn(player)) return;
        MinecraftServer server = player.getServer();
        if (server == null) return;
        state(player.getUUID()).scheduler.schedule(advancementId, server.getTickCount());
    }

    public static void tick(MinecraftServer server) {
        if (STATES.isEmpty()) return;
        long nowTick = server.getTickCount();
        for (Map.Entry<UUID, PlayerDialogueState> entry : STATES.entrySet()) {
            PlayerDialogueState playerState = entry.getValue();
            if (!playerState.scheduler.hasPending()) continue;
            ServerPlayer player = findOnlinePlayer(server, entry.getKey());
            if (player == null) {
                playerState.scheduler.clearPending();
                continue;
            }
            ResourceLocation ready = playerState.scheduler.pollReady(nowTick, isNaviNearby(player));
            if (ready == null) continue;
            String line = catalog(isChinese(player)).achievementLine(ready);
            if (line != null) speak(player, line);
        }
    }

    public static boolean interact(ServerPlayer player, NaviCreature navi) {
        if (navi.ownerUuid() == null || !navi.ownerUuid().equals(player.getUUID())) return false;
        if (!navi.isAlive() || navi.level() != player.level()) return false;
        DialogueCatalog catalog = catalog(isChinese(player));
        Set<ResourceLocation> milestones = completedMilestones(player);
        PlayerDialogueState playerState = state(player.getUUID());
        String line = selectChatLine(catalog, milestones, player.getRandom(), playerState.lastChatLine);
        playerState.lastChatLine = line;
        speak(player, line);
        return true;
    }

    public static boolean isNaviNearby(ServerPlayer player) {
        if (!player.isAlive() || !NaviService.isActive(player)) return false;
        UUID naviId = NaviCreature.savedNaviId(player).orElse(null);
        if (naviId == null) return false;
        return NaviCreature.findOwned(player.serverLevel(), naviId)
                .filter(navi -> player.getUUID().equals(navi.ownerUuid()))
                .filter(navi -> navi.distanceToSqr(player) <= NEARBY_DISTANCE_SQR)
                .isPresent();
    }

    public static void clearPending(ServerPlayer player) {
        PlayerDialogueState playerState = STATES.get(player.getUUID());
        if (playerState != null) playerState.scheduler.clearPending();
    }

    public static void onLogout(ServerPlayer player) {
        STATES.remove(player.getUUID());
    }

    public static void onServerStopping() {
        STATES.clear();
    }

    private static boolean isNaviPresentForEarn(ServerPlayer player) {
        if (!player.isAlive() || !NaviService.isActive(player)) return false;
        UUID naviId = NaviCreature.savedNaviId(player).orElse(null);
        if (naviId == null) return false;
        Optional<NaviCreature> local = NaviCreature.findOwned(player.serverLevel(), naviId);
        if (local.isPresent()) {
            NaviCreature navi = local.get();
            return player.getUUID().equals(navi.ownerUuid())
                    && navi.distanceToSqr(player) <= NEARBY_DISTANCE_SQR;
        }
        // Forge fires AdvancementEarnEvent for dimension-change advancements right before
        // PlayerChangedDimensionEvent respawns Navi in the destination level.
        MinecraftServer server = player.getServer();
        if (server == null) return false;
        for (ServerLevel other : server.getAllLevels()) {
            if (other == player.serverLevel()) continue;
            Optional<NaviCreature> transferring = NaviCreature.findOwned(other, naviId);
            if (transferring.isPresent() && player.getUUID().equals(transferring.get().ownerUuid())) {
                return true;
            }
        }
        return false;
    }

    @Nullable
    private static ServerPlayer findOnlinePlayer(MinecraftServer server, UUID uuid) {
        ServerPlayer listed = server.getPlayerList().getPlayer(uuid);
        if (listed != null) return listed;
        for (ServerLevel level : server.getAllLevels()) {
            Player local = level.getPlayerByUUID(uuid);
            if (local instanceof ServerPlayer player && !player.isRemoved()) return player;
        }
        return null;
    }

    private static Set<ResourceLocation> completedMilestones(ServerPlayer player) {
        MinecraftServer server = player.getServer();
        if (server == null) return Set.of();
        Set<ResourceLocation> completed = new HashSet<>();
        for (ResourceLocation id : ALL_STAGE_MILESTONES) {
            Advancement advancement = server.getAdvancements().getAdvancement(id);
            if (advancement != null && player.getAdvancements().getOrStartProgress(advancement).isDone()) {
                completed.add(id);
            }
        }
        return completed;
    }

    private static void speak(ServerPlayer player, String line) {
        boolean chinese = isChinese(player);
        player.sendSystemMessage(Component.literal((chinese ? "娜薇：" : "Navi: ") + line));
        player.playNotifySound(ZSSRegistries.NAVI_INTERACT.get(), SoundSource.NEUTRAL, 0.8F, 1.0F);
    }

    private static boolean isChinese(ServerPlayer player) {
        return "zh_cn".equalsIgnoreCase(player.getLanguage());
    }

    private static PlayerDialogueState state(UUID playerId) {
        return STATES.computeIfAbsent(playerId, ignored -> new PlayerDialogueState());
    }

    @SafeVarargs
    private static Set<ResourceLocation> union(Set<ResourceLocation>... sets) {
        Set<ResourceLocation> all = new HashSet<>();
        for (Set<ResourceLocation> set : sets) all.addAll(set);
        return Set.copyOf(all);
    }

    private static boolean hasAny(Collection<ResourceLocation> completed, Set<ResourceLocation> milestones) {
        for (ResourceLocation milestone : milestones) {
            if (completed.contains(milestone)) return true;
        }
        return false;
    }

    static DialogueCatalog catalog(boolean chinese) {
        return chinese ? Dialogues.CHINESE : Dialogues.ENGLISH;
    }

    static EnumSet<ChatCategory> activeChatCategories(Collection<ResourceLocation> completedMilestones) {
        EnumSet<ChatCategory> categories = EnumSet.of(
                ChatCategory.MC_TRIVIA,
                ChatCategory.ZSS_KNOWLEDGE,
                ChatCategory.DAILY
        );
        boolean reachedMid = hasAny(completedMilestones, MID_STAGE_MILESTONES);
        boolean reachedLate = hasAny(completedMilestones, LATE_STAGE_MILESTONES);
        boolean reachedMaster = hasAny(completedMilestones, MASTER_STAGE_MILESTONES);
        if (!reachedLate && !reachedMaster) categories.add(ChatCategory.PROGRESS_EARLY);
        if (reachedMid && !reachedMaster) categories.add(ChatCategory.PROGRESS_MID);
        if (reachedLate) categories.add(ChatCategory.PROGRESS_LATE);
        if (reachedMaster) categories.add(ChatCategory.PROGRESS_MASTER);
        return categories;
    }

    static String selectChatLine(DialogueCatalog catalog, Collection<ResourceLocation> completedMilestones,
                                 RandomSource random, @Nullable String previousLine) {
        List<String> candidates = new ArrayList<>();
        for (ChatCategory category : activeChatCategories(completedMilestones)) {
            candidates.addAll(catalog.chatLines(category));
        }
        if (candidates.size() == 1) return candidates.get(0);
        if (previousLine != null) {
            List<String> fresh = new ArrayList<>(candidates.size());
            for (String candidate : candidates) {
                if (!candidate.equals(previousLine)) fresh.add(candidate);
            }
            if (!fresh.isEmpty()) return fresh.get(random.nextInt(fresh.size()));
        }
        return candidates.get(random.nextInt(candidates.size()));
    }

    static DialogueCatalog loadCatalog(String path) {
        Map<ResourceLocation, String> achievements = new LinkedHashMap<>();
        EnumMap<ChatCategory, List<String>> chatPools = new EnumMap<>(ChatCategory.class);
        String currentSection = null;
        ChatCategory currentChatCategory = null;
        String pendingAchievementLine = null;
        boolean inComment = false;

        try (var stream = Objects.requireNonNull(NaviDialogueService.class.getResourceAsStream(path), path);
             var reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            for (String raw; (raw = reader.readLine()) != null;) {
                String line = raw.trim();
                if (inComment) {
                    if (line.contains("-->")) inComment = false;
                    continue;
                }
                if (line.startsWith("<!--")) {
                    if (!line.contains("-->")) inComment = true;
                    continue;
                }
                if (line.isEmpty() || line.startsWith("# ")) {
                    continue;
                }
                if (line.startsWith("## ")) {
                    flushAchievement(path, currentSection, currentChatCategory, pendingAchievementLine, achievements);
                    pendingAchievementLine = null;
                    String header = line.substring(3).trim();
                    int pipe = header.indexOf('|');
                    currentSection = (pipe >= 0 ? header.substring(0, pipe) : header).trim();
                    currentChatCategory = ChatCategory.fromHeader(currentSection);
                    if (currentChatCategory != null) {
                        if (chatPools.containsKey(currentChatCategory)) {
                            throw new IllegalStateException("Duplicate chat category in " + path + ": " + currentSection);
                        }
                        chatPools.put(currentChatCategory, new ArrayList<>());
                    }
                    continue;
                }
                if (currentSection == null || !line.startsWith("- ")) continue;
                String text = line.substring(2).trim();
                if (text.isEmpty()) continue;
                if (currentChatCategory != null) {
                    chatPools.get(currentChatCategory).add(text);
                } else {
                    if (pendingAchievementLine != null) {
                        throw new IllegalStateException("Multiple achievement lines in " + path + " for " + currentSection);
                    }
                    pendingAchievementLine = text;
                }
            }
            flushAchievement(path, currentSection, currentChatCategory, pendingAchievementLine, achievements);
        } catch (IOException exception) {
            throw new IllegalStateException("Cannot load Navi dialogue: " + path, exception);
        }

        if (achievements.isEmpty()) {
            throw new IllegalStateException("Empty Navi advancement dialogue catalog: " + path);
        }
        for (ChatCategory category : ChatCategory.values()) {
            List<String> lines = chatPools.get(category);
            if (lines == null || lines.isEmpty()) {
                throw new IllegalStateException("Missing Navi chat category " + category.header() + " in " + path);
            }
        }
        return new DialogueCatalog(achievements, chatPools);
    }

    private static void flushAchievement(String path, @Nullable String section, @Nullable ChatCategory chatCategory,
                                         @Nullable String line, Map<ResourceLocation, String> target) {
        if (section == null || chatCategory != null) return;
        ResourceLocation id = ResourceLocation.tryParse(section);
        if (id == null) throw new IllegalStateException("Invalid advancement ID in " + path + ": " + section);
        if (line == null || line.isEmpty()) {
            throw new IllegalStateException("Missing Navi achievement line in " + path + " for " + id);
        }
        if (target.put(id, line) != null) {
            throw new IllegalStateException("Duplicate Navi achievement entry in " + path + " for " + id);
        }
    }

    enum ChatCategory {
        MC_TRIVIA("chat:mc_trivia"),
        ZSS_KNOWLEDGE("chat:zss_knowledge"),
        DAILY("chat:daily"),
        PROGRESS_EARLY("chat:progress_early"),
        PROGRESS_MID("chat:progress_mid"),
        PROGRESS_LATE("chat:progress_late"),
        PROGRESS_MASTER("chat:progress_master");

        private final String header;

        ChatCategory(String header) {
            this.header = header;
        }

        String header() {
            return header;
        }

        @Nullable
        static ChatCategory fromHeader(String header) {
            for (ChatCategory category : values()) {
                if (category.header.equals(header)) return category;
            }
            return null;
        }
    }

    static final class DialogueCatalog {
        private final Map<ResourceLocation, String> achievements;
        private final EnumMap<ChatCategory, List<String>> chatPools;

        private DialogueCatalog(Map<ResourceLocation, String> achievements,
                                EnumMap<ChatCategory, List<String>> chatPools) {
            this.achievements = Collections.unmodifiableMap(new LinkedHashMap<>(achievements));
            EnumMap<ChatCategory, List<String>> copy = new EnumMap<>(ChatCategory.class);
            for (Map.Entry<ChatCategory, List<String>> entry : chatPools.entrySet()) {
                copy.put(entry.getKey(), List.copyOf(entry.getValue()));
            }
            this.chatPools = copy;
        }

        @Nullable
        String achievementLine(ResourceLocation id) {
            return achievements.get(id);
        }

        boolean containsAchievement(ResourceLocation id) {
            return achievements.containsKey(id);
        }

        Set<ResourceLocation> achievementIds() {
            return achievements.keySet();
        }

        List<String> chatLines(ChatCategory category) {
            return chatPools.getOrDefault(category, List.of());
        }

        int totalChatLines() {
            int sum = 0;
            for (List<String> lines : chatPools.values()) sum += lines.size();
            return sum;
        }
    }

    static final class AchievementScheduler {
        private static final long MAX_DEBOUNCE_TICKS = ADVANCEMENT_DELAY_TICKS * 2L;

        private ResourceLocation pendingAdvancement;
        private long firstPendingTick = -1L;
        private long speakAtTick = -1L;
        private long lastSpokenTick = Long.MIN_VALUE;

        void schedule(ResourceLocation advancementId, long nowTick) {
            if (this.pendingAdvancement == null) {
                this.firstPendingTick = nowTick;
            }
            this.pendingAdvancement = Objects.requireNonNull(advancementId);
            long debounced = Math.min(nowTick + ADVANCEMENT_DELAY_TICKS, firstPendingTick + MAX_DEBOUNCE_TICKS);
            long earliestByCooldown = lastSpokenTick == Long.MIN_VALUE
                    ? debounced
                    : lastSpokenTick + MESSAGE_COOLDOWN_TICKS;
            this.speakAtTick = Math.max(debounced, earliestByCooldown);
        }

        @Nullable
        ResourceLocation pollReady(long nowTick, boolean naviNearby) {
            if (pendingAdvancement == null || nowTick < speakAtTick) return null;
            ResourceLocation ready = pendingAdvancement;
            pendingAdvancement = null;
            firstPendingTick = -1L;
            speakAtTick = -1L;
            if (!naviNearby) return null;
            lastSpokenTick = nowTick;
            return ready;
        }

        void clearPending() {
            pendingAdvancement = null;
            firstPendingTick = -1L;
            speakAtTick = -1L;
        }

        boolean hasPending() {
            return pendingAdvancement != null;
        }

        @Nullable
        ResourceLocation pendingAdvancement() {
            return pendingAdvancement;
        }

        long speakAtTick() {
            return speakAtTick;
        }

        long lastSpokenTick() {
            return lastSpokenTick;
        }
    }

    private static final class PlayerDialogueState {
        private final AchievementScheduler scheduler = new AchievementScheduler();
        @Nullable
        private String lastChatLine;
    }

    private static final class Dialogues {
        private static final DialogueCatalog CHINESE = loadCatalog(CHINESE_PATH);
        private static final DialogueCatalog ENGLISH = loadCatalog(ENGLISH_PATH);
    }
}
