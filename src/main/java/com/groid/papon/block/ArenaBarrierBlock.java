package com.groid.papon.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.EntityCollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The coliseum's invisible railing over the podium wall: solid to players only, so the challenger
 * stays down in the sand and the stands stay the fans'. Nothing else bumps into it (his flight,
 * thrown things, arrows); it cannot be seen, aimed at or broken.
 */
public class ArenaBarrierBlock extends Block {
    /** How much of it there is, in sixteenths from the bottom: a slope to walk up (boss/VivaEntity's back). The railing is all of it. */
    public static final IntegerProperty HEIGHT = IntegerProperty.create("height", 1, 16);
    private static final VoxelShape[] SHAPES = new VoxelShape[17];

    static { for (int i = 1; i <= 16; i++) SHAPES[i] = Block.box(0, 0, 0, 16, i, 16); }

    public ArenaBarrierBlock(Properties props) {
        super(props);
        registerDefaultState(defaultBlockState().setValue(HEIGHT, 16));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(HEIGHT); }

    @Override
    public RenderShape getRenderShape(BlockState state) { return RenderShape.INVISIBLE; }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) { return Shapes.empty(); }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return ctx instanceof EntityCollisionContext ec && ec.getEntity() instanceof Player ? SHAPES[state.getValue(HEIGHT)] : Shapes.empty();
    }

    @Override
    public boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) { return true; }

    @Override
    public float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) { return 1.0F; }
}
