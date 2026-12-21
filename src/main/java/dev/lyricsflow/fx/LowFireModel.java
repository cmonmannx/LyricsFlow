package dev.lyricsflow.fx;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.BlockModelPart;
import net.minecraft.client.renderer.block.model.BlockStateModel;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import org.joml.Vector3f;
import org.joml.Vector3fc;

/** Yerdeki ateşin alçak hali: dörtgenler bloğun tabanına doğru basılır (tavandaki ateş olduğu gibi kalır). */
public final class LowFireModel implements BlockStateModel {
    private static final Map<BlockStateModel, LowFireModel> MODELS = new WeakHashMap<>();
    private final BlockStateModel inner;
    private final float scale;
    private final Map<BlockModelPart, BlockModelPart> parts = new WeakHashMap<>();

    private LowFireModel(BlockStateModel inner, float scale) {
        this.inner = inner;
        this.scale = scale;
    }

    public static synchronized BlockStateModel of(BlockStateModel inner, float scale) {
        LowFireModel m = MODELS.get(inner);
        if (m == null || m.scale != scale) {
            m = new LowFireModel(inner, scale);
            MODELS.put(inner, m);
        }

        return m;
    }

    @Override
    public void collectParts(RandomSource random, List<BlockModelPart> out) {
        List<BlockModelPart> tmp = new ArrayList<>(2);
        this.inner.collectParts(random, tmp);
        synchronized (this.parts) {
            for (BlockModelPart p : tmp) {
                out.add(this.parts.computeIfAbsent(p, Part::new));
            }
        }
    }

    @Override
    public TextureAtlasSprite particleIcon() {
        return this.inner.particleIcon();
    }

    private final class Part implements BlockModelPart {
        private final BlockModelPart inner;
        private final Map<Direction, List<BakedQuad>> quads = new java.util.HashMap<>();
        private List<BakedQuad> general;

        Part(BlockModelPart inner) {
            this.inner = inner;
        }

        @Override
        public synchronized List<BakedQuad> getQuads(Direction side) {
            if (side == null) {
                if (this.general == null) {
                    this.general = squash(this.inner.getQuads(null));
                }

                return this.general;
            }

            return this.quads.computeIfAbsent(side, d -> squash(this.inner.getQuads(d)));
        }

        @Override
        public boolean useAmbientOcclusion() {
            return this.inner.useAmbientOcclusion();
        }

        @Override
        public TextureAtlasSprite particleIcon() {
            return this.inner.particleIcon();
        }
    }

    private List<BakedQuad> squash(List<BakedQuad> in) {
        List<BakedQuad> out = new ArrayList<>(in.size());
        for (BakedQuad q : in) {
            // Tavandaki ateş (aşağı bakan yüzler) yerinde kalsın.
            out.add(q.direction() == Direction.DOWN ? q : new BakedQuad(
                this.low(q.position0()), this.low(q.position1()), this.low(q.position2()), this.low(q.position3()),
                q.packedUV0(), q.packedUV1(), q.packedUV2(), q.packedUV3(),
                q.tintIndex(), q.direction(), q.sprite(), q.shade(), q.lightEmission()
            ));
        }

        return out;
    }

    private Vector3fc low(Vector3fc p) {
        return new Vector3f(p.x(), p.y() * this.scale, p.z());
    }
}
