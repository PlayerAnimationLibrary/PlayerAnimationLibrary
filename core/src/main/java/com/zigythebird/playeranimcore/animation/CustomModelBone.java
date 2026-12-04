package com.zigythebird.playeranimcore.animation;

import com.google.gson.*;
import com.zigythebird.playeranimcore.math.Vec3f;
import com.zigythebird.playeranimcore.network.NetworkUtils;
import com.zigythebird.playeranimcore.util.JsonUtil;
import org.jetbrains.annotations.Nullable;
import org.redlance.smalt.MediaException;

import java.lang.reflect.Type;
import java.util.Base64;
import java.util.Objects;
import java.util.regex.Pattern;

public record CustomModelBone(
        Vec3f pivot,
        @Nullable AnimationImage texture,
        @Nullable JsonArray elements,
        @Nullable String parent
) {
    private static final Pattern RESOURCE_LOCATION = Pattern.compile("^([a-z0-9_.-]+:)?[a-z0-9/._-]+$");

    public CustomModelBone(Vec3f pivot, @Nullable AnimationImage texture, @Nullable JsonArray elements) {
        this(pivot, texture, elements, null);
    }

    public static class Deserializer implements JsonDeserializer<CustomModelBone> {
        @Override
        public CustomModelBone deserialize(JsonElement json, Type typeOfT, JsonDeserializationContext ctx) throws JsonParseException {
            JsonObject obj = json.getAsJsonObject();
            Vec3f pivot = obj.has("pivot")
                    ? ctx.deserialize(JsonUtil.getAsJsonArray(obj, "pivot"), Vec3f.class)
                    : Vec3f.ZERO;
            JsonArray elements = JsonUtil.getAsJsonArray(obj, "elements", null);

            String parent = JsonUtil.getAsString(obj, "parent", null);
            if (parent != null) {
                if (parent.isEmpty()) {
                    parent = null;
                } else if (!isValidResourceLocation(parent)) {
                    throw new JsonParseException("Invalid parent model id: " + parent);
                }
            }

            return new CustomModelBone(
                    pivot,
                    obj.has("texture") ? ctx.deserialize(obj.get("texture"), AnimationImage.class) : null,
                    elements == null || elements.isEmpty() ? null : NetworkUtils.toNetworkElements(elements),
                    parent
            );
        }
    }

    public static class ImageDeserializer implements JsonDeserializer<AnimationImage> {
        @Override
        public AnimationImage deserialize(JsonElement json, Type typeOfT, JsonDeserializationContext ctx) throws JsonParseException {
            try {
                return AnimationImage.decode(Base64.getDecoder().decode(json.getAsString()), NetworkUtils.MAX_TEXTURE_PIXELS);
            } catch (MediaException | IllegalArgumentException e) {
                throw new JsonParseException(e);
            }
        }
    }

    public boolean hasModelData() {
        return this.parent != null || (this.elements != null && !this.elements.isEmpty());
    }

    public long texturePixels() {
        return this.texture == null ? 0 : (long) this.texture.width() * this.texture.height();
    }

    public static boolean isValidResourceLocation(String id) {
        return id != null && RESOURCE_LOCATION.matcher(id).matches();
    }

    /**
     * A bone without model data hashes as its pivot alone, keeping the UUIDs from before bones had models.
     */
    @Override
    public int hashCode() {
        int h = Objects.hashCode(this.parent);
        h = 31 * h + Objects.hashCode(this.texture);
        h = 31 * h + Objects.hashCode(this.elements);
        return 31 * h + this.pivot.hashCode();
    }
}
