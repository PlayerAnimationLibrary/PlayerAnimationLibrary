package com.zigythebird.playeranim.animation.cmm;

import com.google.gson.JsonArray;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.zigythebird.playeranim.PlayerAnimLibMod;
import com.zigythebird.playeranim.util.AnimationImageTexture;
import com.zigythebird.playeranimcore.PlayerAnimLib;
import com.zigythebird.playeranimcore.animation.AnimationImage;
import com.zigythebird.playeranimcore.animation.CustomModelBone;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.block.dispatch.BlockModelRotation;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.metadata.animation.FrameSize;
import net.minecraft.client.resources.model.*;
import net.minecraft.client.resources.model.cuboid.CuboidModel;
import net.minecraft.client.resources.model.cuboid.CuboidModelElement;
import net.minecraft.client.resources.model.cuboid.ItemModelGenerator;
import net.minecraft.client.resources.model.cuboid.MissingCuboidModel;
import net.minecraft.client.resources.model.cuboid.UnbakedCuboidGeometry;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.geometry.ItemQuads;
import net.minecraft.client.resources.model.geometry.QuadCollection;
import net.minecraft.client.resources.model.geometry.UnbakedGeometry;
import net.minecraft.client.resources.model.sprite.AtlasManager;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.client.resources.model.sprite.MaterialBaker;
import net.minecraft.client.resources.model.sprite.TextureSlots;
import net.minecraft.data.AtlasIds;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.item.ItemDisplayContext;
import org.joml.Vector3fc;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;
import org.lwjgl.system.MemoryUtil;

import java.io.Reader;
import java.lang.ref.Cleaner;
import java.lang.reflect.Type;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Queue;
import java.util.concurrent.atomic.AtomicInteger;

public final class CuboidBoneModel implements BoneModel, ModelBaker, ModelBaker.Interner, ModelDebugName, JsonDeserializationContext {
    private static final AtomicInteger TEXTURE_COUNTER = new AtomicInteger(0);
    /**
     * Render types are cached by texture name for the whole session, so names are reused.
     */
    private static final Queue<Identifier> RELEASED_TEXTURES = new ArrayDeque<>();
    /**
     * For models dropped without close().
     */
    private static final Cleaner CLEANER = Cleaner.create();
    private static final CuboidModelElement.Deserializer ELEMENT_DESERIALIZER = new CuboidModelElement.Deserializer();
    private static final FileToIdConverter MODEL_LISTER = FileToIdConverter.json("models");

    private final @Nullable UnbakedCuboidGeometry ownGeometry;
    private final @Nullable Identifier parentId;
    private final Material.@Nullable Baked customMaterial;
    private final @Nullable RenderType renderType;
    private final Cleaner.@Nullable Cleanable textureRelease;
    private final String debugName;
    private @Nullable TextureAtlasSprite cachedAtlas;
    private List<BlockStateModelPart> parts = List.of();
    private ItemQuads itemQuads = ItemQuads.EMPTY;

    private CuboidBoneModel(String boneName, CustomModelBone data, @Nullable Identifier parentId, @Nullable ResolvedModel parent) {
        this.ownGeometry = parseElements(data.elements());
        this.parentId = parentId;

        if (data.texture() != null) {
            TextureAtlasSprite sprite = loadAtlasSprite(data.texture());
            Identifier textureId = sprite.atlasLocation();
            this.customMaterial = new Material.Baked(sprite, true);
            this.renderType = RenderTypes.entityTranslucent(textureId);
            this.textureRelease = CLEANER.register(this, releaseTexture(textureId));
            this.debugName = textureId.toString();
        } else {
            this.customMaterial = null;
            this.renderType = null;
            this.textureRelease = null;
            this.debugName = boneName;
        }

        try {
            bake(parent);
            if (this.parentId != null || this.customMaterial == null) {
                this.cachedAtlas = currentAtlasMarker();
            }
        } catch (RuntimeException e) {
            close();
            throw e;
        }
    }

    static @Nullable CuboidBoneModel create(String boneName, CustomModelBone data, @Nullable Identifier parentId) {
        boolean hasElements = data.elements() != null && !data.elements().isEmpty();
        ResolvedModel parent = loadParent(parentId);
        if (!hasElements && (parent == null || parent.getTopGeometry() == UnbakedGeometry.EMPTY)) {
            return null;
        }
        return new CuboidBoneModel(boneName, data, parentId, parent);
    }

    private @Nullable UnbakedCuboidGeometry parseElements(@Nullable JsonArray elementsJson) {
        if (elementsJson == null || elementsJson.isEmpty()) return null;
        List<CuboidModelElement> elements = new ArrayList<>(elementsJson.size());
        for (JsonElement element : elementsJson) {
            elements.add(ELEMENT_DESERIALIZER.deserialize(element, CuboidModelElement.class, this));
        }
        return new UnbakedCuboidGeometry(elements);
    }

    private void bake(@Nullable ResolvedModel parent) {
        this.parts = List.of();
        this.itemQuads = ItemQuads.EMPTY;

        UnbakedGeometry geometry = this.ownGeometry != null
                ? this.ownGeometry
                : parent != null ? parent.getTopGeometry() : UnbakedGeometry.EMPTY;
        if (geometry == UnbakedGeometry.EMPTY) return;

        TextureSlots slots = this.customMaterial != null
                ? customTextureSlots(this.customMaterial.sprite().atlasLocation())
                : parent != null ? parent.getTopTextureSlots() : TextureSlots.EMPTY;
        QuadCollection quads = geometry.bake(slots, this, BlockModelRotation.IDENTITY, this);
        if (quads.getAll().isEmpty()) return;

        if (this.customMaterial != null) {
            boolean ao = parent == null || parent.getTopAmbientOcclusion();
            this.parts = List.of(new SimpleModelWrapper(quads, ao, this.customMaterial));
        } else {
            this.itemQuads = ItemQuads.split(quads.getAll());
        }
    }

    private static @Nullable ResolvedModel loadParent(@Nullable Identifier parentId) {
        if (parentId == null) return null;

        ResourceManager resources = Minecraft.getInstance().getResourceManager();
        Map<Identifier, UnbakedModel> models = new HashMap<>();
        for (Identifier id = parentId; id != null && !models.containsKey(id) && !id.equals(ItemModelGenerator.GENERATED_ITEM_MODEL_ID); ) {
            Optional<Resource> resource = resources.getResource(MODEL_LISTER.idToFile(id));
            if (resource.isEmpty()) break;
            try (Reader reader = resource.get().openAsReader()) {
                CuboidModel model = CuboidModel.fromStream(reader);
                models.put(id, model);
                id = model.parent();
            } catch (Exception e) {
                PlayerAnimLib.LOGGER.error("Failed to load parent model {}", id, e);
                break;
            }
        }
        if (!parentId.equals(ItemModelGenerator.GENERATED_ITEM_MODEL_ID) && !models.containsKey(parentId)) {
            PlayerAnimLib.LOGGER.warn("Parent model not found: {}", parentId);
            return null;
        }

        ModelDiscovery discovery = new ModelDiscovery(models, MissingCuboidModel.missingModel());
        discovery.addSpecialModel(ItemModelGenerator.GENERATED_ITEM_MODEL_ID, new ItemModelGenerator());
        discovery.addRoot(resolver -> resolver.markDependency(parentId));
        return discovery.resolve().get(parentId);
    }

    private static TextureSlots customTextureSlots(Identifier textureId) {
        TextureSlots.Data data = new TextureSlots.Data.Builder()
                .addTexture("layer0", new Material(textureId, true))
                .build();
        return new TextureSlots.Resolver().addLast(data).resolve(textureId::toString);
    }

    private static TextureAtlasSprite currentAtlasMarker() {
        return Minecraft.getInstance().getAtlasManager().getAtlasOrThrow(AtlasIds.BLOCKS).missingSprite();
    }

    public Material.@NonNull Baked resolveSlot(TextureSlots slots, String id) {
        if (this.customMaterial != null) {
            return this.customMaterial;
        }
        Material material = slots.getMaterial(id);
        return material != null
                ? resolveMaterial(material)
                : new Material.Baked(Minecraft.getInstance().getAtlasManager().getAtlasOrThrow(AtlasIds.BLOCKS).missingSprite(), false);
    }

    public Material.@NonNull Baked resolveMaterial(Material material) {
        if (this.customMaterial != null) {
            return this.customMaterial;
        }
        AtlasManager atlases = Minecraft.getInstance().getAtlasManager();
        TextureAtlas items = atlases.getAtlasOrThrow(AtlasIds.ITEMS);
        TextureAtlasSprite atlasSprite = items.getSprite(material.sprite());
        if (atlasSprite == items.missingSprite()) {
            atlasSprite = atlases.getAtlasOrThrow(AtlasIds.BLOCKS).getSprite(material.sprite());
        }
        return new Material.Baked(atlasSprite, material.forceTranslucent());
    }

    @Override
    public void submit(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int lightCoords, int overlayCoords, int outlineColor) {
        if (this.cachedAtlas != null) {
            TextureAtlasSprite current = currentAtlasMarker();
            if (current != this.cachedAtlas) {
                bake(loadParent(this.parentId));
                this.cachedAtlas = current;
            }
        }

        if (this.renderType != null) {
            if (this.parts.isEmpty()) return;
            submitNodeCollector.submitBlockModel(
                    poseStack, this.renderType, this.parts,
                    BlockModelRenderState.EMPTY_TINTS, lightCoords, overlayCoords, outlineColor
            );
        } else {
            if (this.itemQuads.isEmpty()) return;
            submitNodeCollector.submitItem(
                    poseStack, ItemDisplayContext.NONE, lightCoords, overlayCoords, outlineColor,
                    BlockModelRenderState.EMPTY_TINTS, this.itemQuads, ItemStackRenderState.FoilType.NONE
            );
        }
    }

    @Override
    public void close() {
        if (this.textureRelease != null) {
            this.textureRelease.clean();
        }
    }

    @Override
    public <T> T deserialize(JsonElement json, Type typeOfT) throws JsonParseException {
        return CuboidModel.GSON.fromJson(json, typeOfT);
    }

    @Override
    public @NonNull String debugName() {
        return this.debugName;
    }

    @Override
    public @NonNull ResolvedModel getModel(@NonNull Identifier location) {
        throw new UnsupportedOperationException();
    }

    @Override
    public @NonNull BlockStateModelPart missingBlockModelPart() {
        throw new UnsupportedOperationException();
    }

    @Override
    @SuppressWarnings("all")
    public @NonNull MaterialBaker materials() {
        return null;
    }

    @Override
    public @NonNull Interner interner() {
        return this;
    }

    @Override
    public @NonNull Vector3fc vector(@NonNull Vector3fc vector) {
        return vector;
    }

    @Override
    public BakedQuad.@NonNull MaterialInfo materialInfo(BakedQuad.@NonNull MaterialInfo material) {
        return material;
    }

    @Override
    public <T> @NonNull T compute(SharedOperationKey<T> key) {
        return key.compute(this);
    }

    private static TextureAtlasSprite loadAtlasSprite(AnimationImage texture) {
        RenderSystem.assertOnRenderThread();
        Identifier texId = Objects.requireNonNullElseGet(RELEASED_TEXTURES.poll(), () -> PlayerAnimLibMod.id("cmb/texture_" + TEXTURE_COUNTER.getAndIncrement()));
        Minecraft.getInstance().getTextureManager().register(texId, new AnimationImageTexture(texId::toString, texture));

        int w = texture.width();
        int h = texture.height();
        // Over the texture's own memory, which closing would free: it is never closed
        NativeImage image = new NativeImage(NativeImage.Format.RGBA, w, h, false, MemoryUtil.memAddress(texture.pixels()));
        SpriteContents contents = new SpriteContents(texId, new FrameSize(w, h), image);
        return new TextureAtlasSprite(texId, contents, w, h, 0, 0, 0);
    }

    private static Runnable releaseTexture(Identifier texture) {
        return () -> Minecraft.getInstance().execute(() -> {
            Minecraft.getInstance().getTextureManager().release(texture);
            RELEASED_TEXTURES.add(texture);
        });
    }
}
