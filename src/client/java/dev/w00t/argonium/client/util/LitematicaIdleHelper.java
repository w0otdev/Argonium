package dev.w00t.argonium.client.util;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.List;

public final class LitematicaIdleHelper {
    private static volatile boolean initialized;
    private static volatile boolean available;
    private static MethodHandle getPlacementMgr;
    private static MethodHandle getAllPlacements;
    private static MethodHandle getSelectionMgr;
    private static MethodHandle getCurrentSelection;
    private static MethodHandle getProjectsMgr;
    private static MethodHandle hasProjectOpen;
    private static MethodHandle hasToolItem;
    private static int cachedLevelId;
    private static long cachedGameTime = Long.MIN_VALUE;
    private static boolean cachedIdle;

    private LitematicaIdleHelper() {}

    private static void initHandles() {
        if (initialized) {
            return;
        }
        initialized = true;
        try {
            ClassLoader cl = LitematicaIdleHelper.class.getClassLoader();
            Class<?> dataMgr = Class.forName("fi.dy.masa.litematica.data.DataManager", false, cl);
            Class<?> placementMgr = Class.forName("fi.dy.masa.litematica.schematic.placement.SchematicPlacementManager", false, cl);
            Class<?> selectionMgr = Class.forName("fi.dy.masa.litematica.selection.SelectionManager", false, cl);
            Class<?> projectsMgr = Class.forName("fi.dy.masa.litematica.schematic.projects.SchematicProjectsManager", false, cl);
            Class<?> areaSelection = Class.forName("fi.dy.masa.litematica.selection.AreaSelection", false, cl);
            Class<?> entityUtils = Class.forName("fi.dy.masa.litematica.util.EntityUtils", false, cl);

            MethodHandles.Lookup lookup = MethodHandles.publicLookup();
            getPlacementMgr = lookup.findStatic(dataMgr, "getSchematicPlacementManager", MethodType.methodType(placementMgr));
            getAllPlacements = lookup.findVirtual(placementMgr, "getAllSchematicsPlacements", MethodType.methodType(List.class));
            getSelectionMgr = lookup.findStatic(dataMgr, "getSelectionManager", MethodType.methodType(selectionMgr));
            getCurrentSelection = lookup.findVirtual(selectionMgr, "getCurrentSelection", MethodType.methodType(areaSelection));
            getProjectsMgr = lookup.findStatic(dataMgr, "getSchematicProjectsManager", MethodType.methodType(projectsMgr));
            hasProjectOpen = lookup.findVirtual(projectsMgr, "hasProjectOpen", MethodType.methodType(boolean.class));
            hasToolItem = lookup.findStatic(entityUtils, "hasToolItem", MethodType.methodType(boolean.class, LivingEntity.class));
            available = true;
        } catch (Throwable ignored) {
            available = false;
        }
    }

    public static boolean isWorldRenderIdle(Minecraft mc) {
        initHandles();
        if (!available || mc == null || mc.player == null || mc.level == null) {
            return false;
        }
        int levelId = System.identityHashCode(mc.level);
        long gameTime = mc.level.getGameTime();
        if (levelId == cachedLevelId && gameTime == cachedGameTime) {
            return cachedIdle;
        }
        boolean idle = false;
        try {
            Object pm = getPlacementMgr.invoke();
            List<?> placements = pm != null ? (List<?>) getAllPlacements.invoke(pm) : null;
            boolean noPlacements = placements == null || placements.isEmpty();
            if (noPlacements) {
                Object sm = getSelectionMgr.invoke();
                Object selection = sm != null ? getCurrentSelection.invoke(sm) : null;
                if (selection == null) {
                    Object prm = getProjectsMgr.invoke();
                    boolean projectOpen = prm != null && (boolean) hasProjectOpen.invoke(prm);
                    if (!projectOpen && !(boolean) hasToolItem.invoke((LivingEntity) mc.player)) {
                        idle = true;
                    }
                }
            }
        } catch (Throwable ignored) {
            available = false;
            return false;
        }
        cachedLevelId = levelId;
        cachedGameTime = gameTime;
        cachedIdle = idle;
        return idle;
    }
}
