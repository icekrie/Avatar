package com.avatarbending;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public final class Net {
    private Net() {}

    /** Client -> server: use ability in slot 0..3 */
    public record UseAbility(int slot) implements CustomPacketPayload {
        public static final Type<UseAbility> TYPE = new Type<>(AvatarBending.id("use_ability"));
        public static final StreamCodec<FriendlyByteBuf, UseAbility> CODEC =
                StreamCodec.composite(ByteBufCodecs.VAR_INT, UseAbility::slot, UseAbility::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** Client -> server: 0 = cycle element (Avatar), 1 = cycle sub-element mode, 2 = Avatar State */
    public record Action(int id) implements CustomPacketPayload {
        public static final Type<Action> TYPE = new Type<>(AvatarBending.id("action"));
        public static final StreamCodec<FriendlyByteBuf, Action> CODEC =
                StreamCodec.composite(ByteBufCodecs.VAR_INT, Action::id, Action::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** Client -> server: flight input while riding Appa (forward -1..1, up -1..1) */
    public record FlyInput(int forward, int up) implements CustomPacketPayload {
        public static final Type<FlyInput> TYPE = new Type<>(AvatarBending.id("fly_input"));
        public static final StreamCodec<FriendlyByteBuf, FlyInput> CODEC =
                StreamCodec.composite(ByteBufCodecs.VAR_INT, FlyInput::forward,
                        ByteBufCodecs.VAR_INT, FlyInput::up, FlyInput::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** Server -> client: full bender state for the HUD */
    public record Sync(int element, int mode, boolean avatar, int level, int xp, int xpNeed,
                       int chi, int maxChi, int state, int[] cd) implements CustomPacketPayload {
        public static final Type<Sync> TYPE = new Type<>(AvatarBending.id("sync"));
        public static final StreamCodec<FriendlyByteBuf, Sync> CODEC = new StreamCodec<>() {
            @Override
            public Sync decode(FriendlyByteBuf b) {
                int element = b.readVarInt();
                int mode = b.readVarInt();
                boolean avatar = b.readBoolean();
                int level = b.readVarInt();
                int xp = b.readVarInt();
                int xpNeed = b.readVarInt();
                int chi = b.readVarInt();
                int maxChi = b.readVarInt();
                int state = b.readVarInt();
                int[] cd = new int[4];
                for (int i = 0; i < 4; i++) cd[i] = b.readVarInt();
                return new Sync(element, mode, avatar, level, xp, xpNeed, chi, maxChi, state, cd);
            }

            @Override
            public void encode(FriendlyByteBuf b, Sync s) {
                b.writeVarInt(s.element);
                b.writeVarInt(s.mode);
                b.writeBoolean(s.avatar);
                b.writeVarInt(s.level);
                b.writeVarInt(s.xp);
                b.writeVarInt(s.xpNeed);
                b.writeVarInt(s.chi);
                b.writeVarInt(s.maxChi);
                b.writeVarInt(s.state);
                for (int i = 0; i < 4; i++) b.writeVarInt(s.cd[i]);
            }
        };

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public static void init() {
        PayloadTypeRegistry.serverboundPlay().register(UseAbility.TYPE, UseAbility.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(Action.TYPE, Action.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(FlyInput.TYPE, FlyInput.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(Sync.TYPE, Sync.CODEC);

        ServerPlayNetworking.registerGlobalReceiver(UseAbility.TYPE,
                (payload, ctx) -> BenderManager.use(ctx.player(), payload.slot()));
        ServerPlayNetworking.registerGlobalReceiver(Action.TYPE,
                (payload, ctx) -> BenderManager.action(ctx.player(), payload.id()));
        ServerPlayNetworking.registerGlobalReceiver(FlyInput.TYPE,
                (payload, ctx) -> Flight.set(ctx.player(), payload.forward(), payload.up()));
    }
}
