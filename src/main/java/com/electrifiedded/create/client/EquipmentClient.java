/*
 * Derived from Create (https://github.com/Creators-of-Create/Create), code licence MIT,
 * Copyright (c) The Create Team / The Creators of Create. Rewritten for 1.12.2.
 */
package com.electrifiedded.create.client;

import com.electrifiedded.archaiclib.modern.block.*;
import com.electrifiedded.archaiclib.modern.client.*;
import com.electrifiedded.archaiclib.modern.kinetics.client.*;
import com.electrifiedded.create.*;
import com.electrifiedded.create.equipment.*;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.*;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.entity.layers.LayerRenderer;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.entity.*;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraftforge.client.event.*;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.client.registry.*;
import net.minecraftforge.fml.common.eventhandler.*;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import javax.vecmath.Matrix4f;
import javax.vecmath.Vector3f;

/** How worn and held things look, and the longer arm on this side. */
public final class EquipmentClient {
    private static final PartialModel COGS = PartialModel.of("create:block/copper_backtank/block_cogs"), SHAFT = PartialModel.of("create:block/copper_backtank/block_shaft_input"),
            BODY = PartialModel.of("create:block/copper_backtank/block"), BOX = PartialModel.of("create:item/package/cardboard_12x12");

    private static ResourceLocation id(String s) { return new ResourceLocation(Reference.MOD_ID, s); }

    static void install() {
        ClientRegistry.bindTileEntitySpecialRenderer(BlockBacktank.Tile.class, new Tank());
        RenderingRegistry.registerEntityRenderingHandler(EntityPotato.class, Shot::new);
        ItemModelParts.add(id("potato_cannon"), PartialModel.of("create:item/potato_cannon/cog"));
        ItemModelParts.inHand(id("cardboard_sword"), PartialModel.of("create:item/cardboard_sword/item_in_hand"));
        grip();
        MinecraftForge.EVENT_BUS.register(EquipmentClient.class);
        for (String s : new String[]{"copycat_panel", "copycat_step"}) DressedModel.add((BlockDressed) (s.endsWith("l") ? AllContent.COPYCAT_PANEL : AllContent.COPYCAT_STEP));
    }
    /** the players' renderers are there after the start */
    static void late() { for (RenderPlayer r : Minecraft.getMinecraft().getRenderManager().getSkinMap().values()) r.addLayer(new Worn(r)); }

    // ---- extendo grip: a lattice of two short and one long pair of bars, pulled in ----

    private static final class Pose {
        final Matrix4f m = new Matrix4f();
        final java.util.ArrayDeque<Matrix4f> kept = new java.util.ArrayDeque<>();
        Pose() { m.setIdentity(); move(.5f, .5f, .5f); }
        void move(float x, float y, float z) { Matrix4f t = new Matrix4f(); t.setIdentity(); t.setTranslation(new Vector3f(x, y, z)); m.mul(t); }
        void rotX(float deg) { Matrix4f t = new Matrix4f(); t.setIdentity(); t.rotX((float) Math.toRadians(deg)); m.mul(t); }
        void rotY(float deg) { Matrix4f t = new Matrix4f(); t.setIdentity(); t.rotY((float) Math.toRadians(deg)); m.mul(t); }
        void push() { kept.push(new Matrix4f(m)); }
        void pop() { m.set(kept.pop()); }
        private int n;
        /** a bar turns around its end */
        void bar(String part) { move(0, .5f, .5f); put("create:item/extendo_grip/" + part); move(0, -.5f, -.5f); }
        void put(String model) {
            Matrix4f c = new Matrix4f(m), back = new Matrix4f();
            back.setIdentity();
            back.setTranslation(new Vector3f(-.5f, -.5f, -.5f));
            c.mul(back);
            String key = "grip" + n++;
            PartialModel p = PartialModel.of(model).turn(key, c);
            ItemModelParts.add(id("extendo_grip"), () -> p.turned(key));
        }
    }
    private static void grip() {
        float half = 12, rest = 156;
        Pose p = new Pose();
        ItemModelParts.add(id("extendo_grip"), PartialModel.of("create:item/extendo_grip/cog"));
        p.move(0, 1 / 16f, -7 / 16f);
        p.push();
        p.rotX(-half); p.bar("thin_short");
        p.move(0, 5.5f / 16, 0); p.rotX(-rest); p.bar("wide_long");
        p.move(0, 11 / 16f, 0); p.rotX(rest); p.move(0, .5f / 16, 0); p.bar("thin_short");
        p.pop();
        p.rotX(-180 + half); p.bar("wide_short");
        p.move(0, 5.5f / 16, 0); p.rotX(rest); p.bar("thin_long");
        p.move(0, 11 / 16f, 0); p.rotX(-rest); p.move(0, .5f / 16, 0); p.bar("wide_short");
        p.move(0, 5.5f / 16, 0); p.rotX(180 - half); p.rotY(180); p.move(0, 0, -4 / 16f);
        p.put("create:block/deployer/hand_pointing");
    }

    /** vanilla looks for mobs only 3 blocks away and lets no hit beyond 6 through */
    @SubscribeEvent
    public static void click(MouseEvent e) {
        Minecraft mc = Minecraft.getMinecraft();
        if (!e.isButtonstate() || mc.currentScreen != null || mc.player == null || mc.player.isSpectator() || !ItemExtendoGrip.held(mc.player)) return;
        int b = e.getButton() - 100;
        boolean attack = b == mc.gameSettings.keyBindAttack.getKeyCode();
        if (!attack && b != mc.gameSettings.keyBindUseItem.getKeyCode() || mc.objectMouseOver != null && mc.objectMouseOver.typeOfHit == RayTraceResult.Type.ENTITY) return;
        Vec3d from = mc.player.getPositionEyes(1), look = mc.player.getLook(1);
        double most = mc.playerController.getBlockReachDistance();
        if (mc.objectMouseOver != null && mc.objectMouseOver.typeOfHit == RayTraceResult.Type.BLOCK) most = Math.min(most, mc.objectMouseOver.hitVec.distanceTo(from));
        Vec3d to = from.add(look.scale(most));
        Entity best = null;
        for (Entity x : mc.world.getEntitiesWithinAABBExcludingEntity(mc.player, new AxisAlignedBB(from, to).grow(1))) {
            RayTraceResult r = !x.canBeCollidedWith() || x.getLowestRidingEntity() == mc.player.getLowestRidingEntity() ? null : x.getEntityBoundingBox().grow(x.getCollisionBorderSize()).calculateIntercept(from, to);
            if (r == null || r.hitVec.distanceTo(from) > most) continue;
            most = r.hitVec.distanceTo(from);
            best = x;
        }
        if (best == null) return;
        ItemExtendoGrip.far(best, attack);
        mc.player.swingArm(EnumHand.MAIN_HAND);
        if (attack) mc.player.resetCooldown();
        e.setCanceled(true);
    }

    @SubscribeEvent
    public static void sink(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.START || !(e.player instanceof EntityPlayerSP) || e.player != Minecraft.getMinecraft().player || !Diving.sinks(e.player)) return;
        MovementInput m = ((EntityPlayerSP) e.player).movementInput;
        Diving.sink(e.player, m.jump, (m.moveForward > 0 || m.moveStrafe != 0) && !m.sneak);
    }

    /** how long the air lasts */
    @SubscribeEvent
    public static void air(RenderGameOverlayEvent.Post e) {
        Minecraft mc = Minecraft.getMinecraft();
        EntityPlayer p = mc.player;
        if (e.getType() != RenderGameOverlayEvent.ElementType.HOTBAR || p == null || p.isCreative() || p.isSpectator() || !p.isInsideOfMaterial(net.minecraft.block.material.Material.WATER)) return;
        ItemStack t = Air.tank(p);
        if (Air.in(t) <= 0 || !(p.getItemStackFromSlot(EntityEquipmentSlot.HEAD).getItem() instanceof Diving)) return;
        ScaledResolution r = e.getResolution();
        int x = r.getScaledWidth() / 2 + 90, y = r.getScaledHeight() - 53, s = Math.max(0, Air.in(t) - 1);
        RenderHelper.enableGUIStandardItemLighting();
        mc.getRenderItem().renderItemIntoGUI(t, x, y);
        RenderHelper.disableStandardItemLighting();
        mc.fontRenderer.drawStringWithShadow(String.format("%d:%02d", s / 60, s % 60), x + 16, y + 5, s < 60 && s % 2 == 0 ? 0xFF5555 : 0xFFFFFF);
        GlStateManager.color(1, 1, 1, 1);
        mc.getTextureManager().bindTexture(net.minecraft.client.gui.Gui.ICONS);
    }

    /** only the box is there */
    @SubscribeEvent
    public static void hide(RenderPlayerEvent.Pre e) {
        if (!Cardboard.hidden(e.getEntityPlayer()) || BOX.model() == null) return;
        e.setCanceled(true);
        EntityPlayer p = e.getEntityPlayer();
        GlStateManager.pushMatrix();
        GlStateManager.translate(e.getX(), e.getY() + (p instanceof EntityPlayerSP ? 0 : .125), e.getZ());
        float yaw = p.prevRenderYawOffset + MathHelper.wrapDegrees(p.renderYawOffset - p.prevRenderYawOffset) * e.getPartialRenderTick();
        GlStateManager.rotate(-yaw, 0, 1, 0);
        double v = Math.min(1, Math.hypot(p.posX - p.prevPosX, p.posZ - p.prevPosZ) * 8);
        GlStateManager.translate(-.5, Math.abs(Math.sin((p.ticksExisted + e.getPartialRenderTick()) * .5)) * v * 2 / 16, -.5);
        Minecraft.getMinecraft().getTextureManager().bindTexture(TextureMap.LOCATION_BLOCKS_TEXTURE);
        RenderHelper.enableStandardItemLighting();
        RotorMesh.draw(BOX.model(), AllContent.COPPER_BACKTANK.getDefaultState());
        GlStateManager.popMatrix();
    }

    private static final class Tank extends KineticRenderer<BlockBacktank.Tile> {
        @Override protected boolean batched() { return true; }
        @Override
        protected void parts(BlockBacktank.Tile t, IBlockState s, float partial) {
            turn(SHAFT.model(), s, EnumFacing.Axis.Y, angle(t, s, EnumFacing.Axis.Y, 1, partial), null, false);
            com.electrifiedded.archaiclib.modern.client.Pose.translate(.5, .5, .5);
            com.electrifiedded.archaiclib.modern.client.Pose.rotate(180 - s.getValue(ModernProps.FACING4).getHorizontalAngle(), 0, 1, 0);
            com.electrifiedded.archaiclib.modern.client.Pose.translate(-.5, -.5, -.5);
            cogs(s, (float) (t.speed() / 4 * KineticClock.time(partial) % 360));
        }
    }
    private static void cogs(IBlockState s, float deg) {
        com.electrifiedded.archaiclib.modern.client.Pose.translate(0, 6.5f / 16, 11f / 16);
        com.electrifiedded.archaiclib.modern.client.Pose.rotate(deg, 1, 0, 0);
        com.electrifiedded.archaiclib.modern.client.Pose.translate(0, -6.5f / 16, -11f / 16);
        RotorMesh.draw(COGS.model(), s);
    }

    private static final class Worn implements LayerRenderer<AbstractClientPlayer> {
        private final RenderPlayer r;
        Worn(RenderPlayer r) { this.r = r; }
        @Override public boolean shouldCombineTextures() { return false; }
        @Override
        public void doRenderLayer(AbstractClientPlayer p, float a, float b, float partial, float c, float d, float f, float scale) {
            if (Air.tank(p).isEmpty() || BODY.model() == null) return;
            IBlockState s = AllContent.COPPER_BACKTANK.getDefaultState();
            GlStateManager.pushMatrix();
            ((ModelBiped) r.getMainModel()).bipedBody.postRender(scale);
            if (p.isSneaking()) GlStateManager.translate(0, .2f, 0);
            GlStateManager.translate(-.5f, 10 / 16f, 1);
            GlStateManager.scale(1, -1, -1);
            r.bindTexture(TextureMap.LOCATION_BLOCKS_TEXTURE);
            GlStateManager.color(1, 1, 1, 1);
            // the model looks north, the back is south
            GlStateManager.translate(.5, .5, .5);
            GlStateManager.rotate(180, 0, 1, 0);
            GlStateManager.translate(-.5, -.5, -.5);
            RotorMesh.draw(BODY.model(), s);
            GlStateManager.translate(0, -3f / 16, 0);
            RotorMesh.draw(SHAFT.model(), s);
            GlStateManager.translate(0, 3f / 16, 0);
            cogs(s, (float) (2 * KineticClock.time(partial) % 360));
            GlStateManager.popMatrix();
        }
    }

    private static final class Shot extends Render<EntityPotato> {
        Shot(RenderManager m) { super(m); shadowSize = .1f; }
        @Override
        public void doRender(EntityPotato e, double x, double y, double z, float yaw, float partial) {
            if (e.item().isEmpty()) return;
            GlStateManager.pushMatrix();
            GlStateManager.translate(x, y + e.height / 2, z);
            GlStateManager.enableRescaleNormal();
            float t = e.ticksExisted + partial;
            if (e.straight()) {
                Vec3d v = new Vec3d(e.motionX, e.motionY, e.motionZ);
                GlStateManager.rotate((float) Math.toDegrees(MathHelper.atan2(v.x, v.z)), 0, 1, 0);
                GlStateManager.rotate(270 + (float) Math.toDegrees(MathHelper.atan2(v.y, Math.hypot(v.x, v.z))), 1, 0, 0);
                GlStateManager.rotate(t * 20 % 360, 0, 1, 0);
                GlStateManager.rotate(-140, 0, 0, 1);
            } else {
                GlStateManager.rotate(t * 40 % 360, 0, 1, 0);
                GlStateManager.rotate(t * 40 % 360, 1, 0, 0);
            }
            GlStateManager.scale(.5, .5, .5);
            bindTexture(TextureMap.LOCATION_BLOCKS_TEXTURE);
            Minecraft.getMinecraft().getRenderItem().renderItem(e.item(), ItemCameraTransforms.TransformType.NONE);
            GlStateManager.disableRescaleNormal();
            GlStateManager.popMatrix();
        }
        @Override protected ResourceLocation getEntityTexture(EntityPotato e) { return TextureMap.LOCATION_BLOCKS_TEXTURE; }
    }
}
