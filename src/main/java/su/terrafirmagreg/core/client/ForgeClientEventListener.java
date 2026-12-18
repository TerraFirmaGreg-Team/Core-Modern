package su.terrafirmagreg.core.client;

import com.alekiponi.alekiships.AlekiShips;
import com.alekiponi.alekiships.client.render.entity.vehicle.RowboatRenderer;
import com.alekiponi.alekiships.client.render.entity.vehicle.SloopConstructionRenderer;
import com.alekiponi.alekiships.client.render.entity.vehicle.SloopRenderer;
import com.alekiponi.alekiships.client.resources.PaintedTextureGenerator;
import com.alekiponi.alekiships.util.CommonHelper;
import com.alekiponi.firmaciv.client.render.entity.vehicle.CanoeRenderer;
import com.cake.struts.compat.flywheel.StrutsFlywheelCompatLoader;

import net.dries007.tfc.client.TFCColors;
import net.dries007.tfc.client.render.entity.SimpleMobRenderer;
import net.dries007.tfc.common.blocks.TFCBlocks;
import net.dries007.tfc.common.blocks.soil.ConnectedGrassBlock;
import net.minecraft.client.Minecraft;
import net.minecraft.client.color.block.BlockColor;
import net.minecraft.client.color.item.ItemColor;
import net.minecraft.client.model.CamelModel;
import net.minecraft.client.player.Input;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.event.*;
import net.minecraftforge.client.event.ComputeFovModifierEvent;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.ChunkEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import appeng.api.util.AEColor;
import appeng.client.render.StaticItemColor;

import su.terrafirmagreg.core.TFGCore;
import su.terrafirmagreg.core.client.asphalt.AsphaltRoadColorHandlers;
import su.terrafirmagreg.core.client.overlay.IntoxicatedBlackoutOverlay;
import su.terrafirmagreg.core.client.renderer.CloudRendererHelper;
import su.terrafirmagreg.core.client.renderer.SkyboxRenderer;
import su.terrafirmagreg.core.client.shaders.IntoxicatedShaderHandler;
import su.terrafirmagreg.core.common.data.*;
import su.terrafirmagreg.core.common.data.blocks.TFGBlocks;
import su.terrafirmagreg.core.common.data.blocks.TFGBlocks_Earth;
import su.terrafirmagreg.core.common.data.blocks.TFGBlocks_Venus;
import su.terrafirmagreg.core.common.data.items.TFGItems;
import su.terrafirmagreg.core.common.effect.IntoxicatedEffect;
import su.terrafirmagreg.core.common.entity.camels.TFCBactrianCamelModel;
import su.terrafirmagreg.core.common.entity.camels.TFCBactrianCamelRenderer;
import su.terrafirmagreg.core.common.food.nutrient.NutrientEffectsHandler;
import su.terrafirmagreg.core.common.perf.SupportCache;

@Mod.EventBusSubscriber(modid = TFGCore.MOD_ID, value = Dist.CLIENT)
@OnlyIn(Dist.CLIENT)
public class ForgeClientEventListener {

    /**
     * Evict client-side SupportCache chunk to prevent stale cache info.
     * Clients don't get placement/removal updates for chunks that aren't in range, so we can't trust the cache
     * for those chunks.
     */
    @SubscribeEvent
    public static void onChunkUnload(ChunkEvent.Unload event) {
        if (event.getLevel() instanceof Level level) {
            ChunkPos pos = event.getChunk().getPos();
            SupportCache.forLevel(level).evictChunk(pos.x, pos.z);
        }
    }

    /**
     * Prevents FOV change for custom speed modifiers.
     */
    @SubscribeEvent
    public static void onComputeFovModifier(ComputeFovModifierEvent event) {
        if (Minecraft.getInstance().options.fovEffectScale().get() <= 0) {
            return;
        }

        Player player = event.getPlayer();
        AttributeInstance speedAttr = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speedAttr != null) {
            AttributeModifier grainModifier = speedAttr.getModifier(NutrientEffectsHandler.GRAIN_SPEED_MODIFIER_UUID);
            if (grainModifier != null) {
                float walkingSpeed = player.getAbilities().getWalkingSpeed();
                if (walkingSpeed > 0) {
                    double speedWithGrain = speedAttr.getValue();
                    double speedWithoutGrain = speedWithGrain / (1.0 + grainModifier.getAmount());

                    float fWith = (float) ((speedWithGrain / walkingSpeed + 1.0) / 2.0);
                    float fWithout = (float) ((speedWithoutGrain / walkingSpeed + 1.0) / 2.0);

                    if (fWith > 0) {
                        event.setNewFovModifier(event.getNewFovModifier() * (fWithout / fWith));
                    }
                }
            }
        }
    }

    public static void registerColorHandlerBlocks(RegisterColorHandlersEvent.Block event) {
        final BlockColor grassColor = (state, level, pos, tintIndex) -> TFCColors.getGrassColor(pos, tintIndex);
        final BlockColor tallGrassColor = (state, level, pos, tintIndex) -> TFCColors.getTallGrassColor(pos, tintIndex);
        final BlockColor magmaColor = (blockState, blockAndTintGetter, blockPos, i) -> 0xFF5500;
        final BlockColor grassBlockColor = (state, level, pos, tintIndex) -> state.getValue(ConnectedGrassBlock.SNOWY) || tintIndex != 1 ? -1 : grassColor.getColor(state, level, pos, tintIndex);

        event.register(tallGrassColor,
                TFGBlocks_Earth.PLANTS.get(TFGPlant.RED_OAT_GRASS).get());
        event.register(grassColor,
                TFGBlocks_Earth.PLANTS.get(TFGPlant.CYCAD).get(),
                TFGBlocks_Earth.PLANTS.get(TFGPlant.CYCAD_PLANT).get(),
                TFGBlocks_Earth.PLANTS.get(TFGPlant.TANK_BROMELIAD).get());
        event.register(grassBlockColor,
                TFGBlocks_Earth.ALFISOL_GRASS.get(),
                TFGBlocks_Earth.ALFISOL_CLAY_GRASS.get(),
                TFGBlocks_Earth.MOLLISOL_GRASS.get(),
                TFGBlocks_Earth.MOLLISOL_CLAY_GRASS.get(),
                TFGBlocks_Earth.OXISOL_GRASS.get(),
                TFGBlocks_Earth.OXISOL_CLAY_GRASS.get(),
                TFGBlocks_Earth.PODZOL_GRASS.get(),
                TFGBlocks_Earth.PODZOL_CLAY_GRASS.get());
        event.register(magmaColor, Blocks.MAGMA_BLOCK);
        event.register(magmaColor, TFGBlocks_Venus.DEEPSLATE_MAGMA.get());
        event.register(magmaColor, TFGBlocks_Venus.FLAVOLITE_MAGMA.get());
        event.register(magmaColor, TFGBlocks_Venus.MOON_DEEPSLATE_MAGMA.get());
        event.register(magmaColor, TFGBlocks_Venus.RED_GRANITE_MAGMA.get());
        event.register(magmaColor, TFGBlocks_Venus.SANDY_JADESTONE_MAGMA.get());
        event.register(magmaColor, TFGBlocks_Venus.SCORCHIA_MAGMA.get());
        event.register(magmaColor, TFGBlocks_Venus.VENUS_STONE_MAGMA.get());
        TFCBlocks.MAGMA_BLOCKS.values().forEach(registryObject -> {
            event.register(magmaColor, registryObject.get());
        });

        event.register((bs, batg, bp, i) -> 0xe8e8d8, TFGBlocks.SULFUR_FUMES.get());
        event.register((bs, batg, bp, i) -> 0xa3c0cc, TFGBlocks.GEYSER_SLURRY.get());

        AsphaltRoadColorHandlers.registerBlocks(event);
    }

    public static void registerColorHandlerItems(RegisterColorHandlersEvent.Item event) {
        final ItemColor grassColor = (stack, tintIndex) -> TFCColors.getGrassColor(null, tintIndex);

        event.register(grassColor,
                TFGBlocks_Earth.PLANTS.get(TFGPlant.RED_OAT_GRASS).get());

        AsphaltRoadColorHandlers.registerItems(event);

        event.register(new StaticItemColor(AEColor.TRANSPARENT), TFGItems.ORDER_TERMINAL.get());
    }

    public static void registerRenderers(final EntityRenderersEvent.RegisterRenderers event) {
        StrutsFlywheelCompatLoader.registerStrutVisual(TFGBlockEntities.STRUT.get());

        event.registerEntityRenderer(TFGEntities.DROMEDARY_CAMEL.get(), ctx -> new SimpleMobRenderer.Builder<>(ctx, CamelModel::new, "dromedary_camel").shadow(0.7f)
                .texture((e) -> ResourceLocation.withDefaultNamespace("textures/entity/camel/camel.png")).build());
        event.registerEntityRenderer(TFGEntities.BACTRIAN_CAMEL.get(),
                ctx -> new TFCBactrianCamelRenderer<>(ctx, new TFCBactrianCamelModel(ctx.bakeLayer(TFCBactrianCamelModel.LAYER_LOCATION)), 0.6f));

        for (final TFGWatercraftMaterial material : TFGWatercraftMaterial.values()) {
            if (material.tfgWood.woodKind == TFGWood.WoodKind.SOFT) {
                event.registerEntityRenderer(TFGEntities.CANOES.get(material).get(),
                        context -> new CanoeRenderer(context,
                                TFGCore.id("textures/entity/watercraft/dugout_canoe/" + material.getSerializedName() + ".png")));

            } else if (material.tfgWood.woodKind == TFGWood.WoodKind.HARD) {
                event.registerEntityRenderer(TFGEntities.SLOOPS_UNDER_CONSTRUCTION.get(material).get(),
                        context -> new SloopConstructionRenderer(context,
                                TFGCore.id("textures/entity/watercraft/sloop_construction/" + material.getSerializedName() + ".png")));

                //Both built rowboats and sloops can be dyed, the dyed texture generation happens on the "registerReloadListeners" method below.
                event.registerEntityRenderer(TFGEntities.ROWBOATS.get(material).get(),
                        context -> new RowboatRenderer(context, ResourceLocation.fromNamespaceAndPath(TFGCore.MOD_ID, "textures/entity/watercraft/rowboat/" + material.getSerializedName() + ".png"),
                                CommonHelper.mapOfKeys(DyeColor.class, dyeColor -> TFGCore.id(
                                        "textures/entity/watercraft/rowboat/" + material.getSerializedName() + "/" + dyeColor.getSerializedName()))));

                event.registerEntityRenderer(TFGEntities.SLOOPS.get(material).get(),
                        context -> new SloopRenderer(context, ResourceLocation.fromNamespaceAndPath(TFGCore.MOD_ID, "textures/entity/watercraft/sloop/" + material.getSerializedName() + ".png"),
                                CommonHelper.mapOfKeys(DyeColor.class, dyeColor -> TFGCore.id(
                                        "textures/entity/watercraft/sloop/" + material.getSerializedName() + "/" + dyeColor.getSerializedName()))));
            }
        }
    }

    @SubscribeEvent
    public static void onMovementInputUpdate(MovementInputUpdateEvent event) {
        Player player = event.getEntity();

        // Check intoxication > 0
        float intoxicationLevel = IntoxicatedEffect.getPlayerIntoxicationLevel(player);
        if (intoxicationLevel <= 0.0f) {
            return;
        }

        // Check for IntoxicatedEffect with affectsDriving.
        MobEffectInstance activeInstance = null;
        for (MobEffectInstance instance : player.getActiveEffects()) {
            if (instance.getEffect() instanceof IntoxicatedEffect intoxicated && intoxicated.affectsDriving()) {
                activeInstance = instance;
                break;
            }
        }

        if (activeInstance == null) {
            return;
        }

        int amplifier = activeInstance.getAmplifier();
        boolean isDriving = player.isPassenger();

        // Mess up walking controls only at amplifier >= 2
        if (!isDriving && amplifier < 2) {
            return;
        }

        Input input = event.getInput();
        float time = player.tickCount * 0.07f;
        boolean isMoving = Math.abs(input.forwardImpulse) > 0.01f || Math.abs(input.leftImpulse) > 0.01f;
        float stationaryScale = isMoving ? 1.0f : 0.1f;

        if (isDriving) {
            // Mess with driving controls.
            float multiplier = 2f;
            float baseStrength = (0.8f + ((amplifier * multiplier) / 4f)) * intoxicationLevel * stationaryScale;
            float steerDrift = (Mth.sin(time) * 0.65f + Mth.sin(time * 2.37f + 1.4f) * 0.35f) * baseStrength;
            float throttleDrift = Mth.sin(time * 1.53f + 0.8f) * (baseStrength * 0.5f);

            input.leftImpulse = Mth.clamp(input.leftImpulse + steerDrift, -1.0f, 1.0f);

            if (Math.abs(input.forwardImpulse) > 0.01f) {
                input.forwardImpulse = Mth.clamp(input.forwardImpulse + throttleDrift, -1.0f, 1.0f);
            }
        } else {
            // Mess with walking controls.
            float walkStrength = (0.3f + ((amplifier - 2) * 0.08f)) * intoxicationLevel * stationaryScale;
            float strafeDrift = (Mth.sin(time * 0.9f) * 0.65f + Mth.sin(time * 2.11f + 1.1f) * 0.35f) * walkStrength;
            float forwardDrift = Mth.sin(time * 1.37f + 0.5f) * (walkStrength * 0.4f);

            if (isMoving) {
                input.leftImpulse = Mth.clamp(input.leftImpulse + strafeDrift, -1.0f, 1.0f);
                input.forwardImpulse = Mth.clamp(input.forwardImpulse + forwardDrift, -1.0f, 1.0f);
            }
        }
    }

    @SubscribeEvent
    public static void onRenderLevelStageEvent(RenderLevelStageEvent event) {
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_SKY) {
            SkyboxRenderer.renderVenusSky(event);
        }
    }

    @SubscribeEvent
    public static void onRenderGuiPre(RenderGuiEvent.Pre event) {
        IntoxicatedShaderHandler.renderPostEffect(event.getPartialTick());
    }

    @SubscribeEvent
    public static void onRenderGuiPost(RenderGuiEvent.Post event) {
        IntoxicatedBlackoutOverlay.render(event);
    }

    @SubscribeEvent
    public static void onClientLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        IntoxicatedBlackoutOverlay.reset();
        IntoxicatedShaderHandler.cleanup();
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        CloudRendererHelper.onClientTick();
    }

    public static void registerReloadListeners(final RegisterClientReloadListenersEvent event) {
        ResourceLocation rowboatPaint = ResourceLocation.fromNamespaceAndPath(AlekiShips.MOD_ID, "entity/watercraft/rowboat/paint");
        ResourceLocation sloopPaint = ResourceLocation.fromNamespaceAndPath(AlekiShips.MOD_ID, "entity/watercraft/sloop/paint");

        for (var watercraftMaterial : TFGWatercraftMaterial.values()) {
            if (watercraftMaterial.tfgWood.woodKind != TFGWood.WoodKind.HARD)
                continue;

            event.registerReloadListener(
                    new PaintedTextureGenerator(TFGCore.id("entity/watercraft/rowboat/" + watercraftMaterial.getSerializedName()), rowboatPaint));
            event.registerReloadListener(
                    new PaintedTextureGenerator(TFGCore.id("entity/watercraft/sloop/" + watercraftMaterial.getSerializedName()), sloopPaint));
        }
    }
}
