package net.ildar.wurm.bot;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class SlopeAwareMovementTest {
    @Test
    public void movementAtThirtySlopeDoesNotRequireClimb() {
        SlopeAwareMovement.HeightProvider heights = (x, y) -> x * 3f / 4f;

        boolean requiresClimb = SlopeAwareMovement.requiresClimb(0f, 0f, 4f, 0f, heights);

        assertFalse(requiresClimb);
    }

    @Test
    public void movementAboveThirtySlopeRequiresClimb() {
        SlopeAwareMovement.HeightProvider heights = (x, y) -> x * 3.1f / 4f;

        boolean requiresClimb = SlopeAwareMovement.requiresClimb(0f, 0f, 4f, 0f, heights);

        assertTrue(requiresClimb);
    }

    @Test
    public void longGentleMoveAboveOneTileSlopeDoesNotRequireClimb() {
        SlopeAwareMovement.HeightProvider heights = (x, y) -> x * 5.9f / 8f;

        boolean requiresClimb = SlopeAwareMovement.requiresClimb(0f, 0f, 8f, 0f, heights);

        assertFalse(requiresClimb);
    }

    @Test
    public void midpointSpikeRequiresClimbEvenWhenEndpointsAreSafe() {
        SlopeAwareMovement.HeightProvider heights = (x, y) -> x >= 5.9f && x <= 6.1f ? 10f : 0f;

        boolean requiresClimb = SlopeAwareMovement.requiresClimb(0f, 0f, 8f, 0f, heights);

        assertTrue(requiresClimb);
    }

    @Test
    public void oneTileMidpointSpikeRequiresClimbEvenWhenEndpointsAreSafe() {
        SlopeAwareMovement.HeightProvider heights = (x, y) -> x >= 1.9f && x <= 2.1f ? 10f : 0f;

        boolean requiresClimb = SlopeAwareMovement.requiresClimb(0f, 0f, 4f, 0f, heights);

        assertTrue(requiresClimb);
    }

    @Test
    public void climbPlanUsesLastSafeSampleAsRecoveryPoint() {
        SlopeAwareMovement.HeightProvider heights = (x, y) -> x >= 7.9f ? 10f : 0f;

        SlopeAwareMovement.ClimbPlan plan = SlopeAwareMovement.planMove(0f, 0f, 8f, 0f, heights);

        assertTrue(plan.requiresClimb());
        assertEquals(6f, plan.getRecoveryX(), 0f);
        assertEquals(0f, plan.getRecoveryY(), 0f);
    }

    @Test
    public void walkableClimbPlanDoesNotRequireClimb() {
        SlopeAwareMovement.HeightProvider heights = (x, y) -> x * 5.9f / 8f;

        SlopeAwareMovement.ClimbPlan plan = SlopeAwareMovement.planMove(0f, 0f, 8f, 0f, heights);

        assertFalse(plan.requiresClimb());
    }

    @Test
    public void activeClimbNeedsRecoveryAtConfiguredThreshold() {
        SlopeAwareMovement.RecoveryState state = new SlopeAwareMovement.RecoveryState();
        state.markActive(10f, 20f);

        assertTrue(state.needsRecovery(0.94f, 0.01f, 0.95f));
        assertFalse(state.needsRecovery(0.95f, 0.01f, 0.95f));
    }

    @Test
    public void inactiveClimbDoesNotNeedRecovery() {
        SlopeAwareMovement.RecoveryState state = new SlopeAwareMovement.RecoveryState();

        assertFalse(state.needsRecovery(0.10f, 0f, 0.95f));
    }

    @Test
    public void instanceMarkRecoveryMakesNeedsRecoveryTrueAtThreshold() {
        SlopeAwareMovement movement = new SlopeAwareMovement();

        movement.markRecovery(10f, 20f);

        assertTrue(movement.isRecovering());
        assertEquals(10f, movement.getRecoveryX(), 0f);
        assertEquals(20f, movement.getRecoveryY(), 0f);
        assertTrue(movement.needsRecovery(0.94f, 0.01f, 0.95f));
    }

    @Test
    public void activeRecoveryPointIsNotOverwritten() {
        SlopeAwareMovement movement = new SlopeAwareMovement();

        movement.markRecovery(10f, 20f, 15f, 25f);
        movement.markRecovery(30f, 40f, 35f, 45f);

        assertEquals(10f, movement.getRecoveryX(), 0f);
        assertEquals(20f, movement.getRecoveryY(), 0f);
    }

    @Test
    public void activeRecoveryWorkPointUpdatesToLatestClimbDestination() {
        SlopeAwareMovement movement = new SlopeAwareMovement();

        movement.markRecovery(10f, 20f, 15f, 25f);
        movement.markRecovery(30f, 40f, 35f, 45f);

        assertEquals(35f, movement.getWorkX(), 0f);
        assertEquals(45f, movement.getWorkY(), 0f);
    }

    @Test
    public void hasRecoveredUsesRecoveryStamina() {
        SlopeAwareMovement movement = new SlopeAwareMovement();

        assertFalse(movement.hasRecovered(0.98f, 0f));
        assertTrue(movement.hasRecovered(0.98f, 0.01f));
    }

    @Test
    public void stopClimbingDoesNotToggleWhenClientAlreadyShowsClimbingOff() {
        FakeClimbControls climbControls = new FakeClimbControls(false);
        SlopeAwareMovement movement = new SlopeAwareMovement(climbControls);

        movement.markRecovery(10f, 20f);
        movement.stopClimbing();

        assertEquals(0, climbControls.toggles);
    }

    @Test
    public void stopClimbingTogglesClientWhenClimbingIsStillOn() {
        FakeClimbControls climbControls = new FakeClimbControls(true);
        SlopeAwareMovement movement = new SlopeAwareMovement(climbControls);

        movement.markRecovery(10f, 20f);
        movement.stopClimbing();

        assertEquals(1, climbControls.toggles);
        assertFalse(climbControls.climbing);
    }

    @Test
    public void forceClimbingOffTogglesOffEvenWhenNotRecovering() {
        FakeClimbControls climbControls = new FakeClimbControls(true);
        SlopeAwareMovement movement = new SlopeAwareMovement(climbControls);

        // climbing is on but recovery state is inactive (edge case)
        movement.forceClimbingOff();

        assertFalse(climbControls.climbing);
        assertEquals(1, climbControls.toggles);
        assertFalse(movement.isRecovering());
    }

    @Test
    public void forceClimbingOffWorksWhenRecovering() {
        FakeClimbControls climbControls = new FakeClimbControls(true);
        SlopeAwareMovement movement = new SlopeAwareMovement(climbControls);

        movement.markRecovery(10f, 20f);
        assertTrue(movement.isRecovering());

        movement.forceClimbingOff();

        assertFalse(climbControls.climbing);
        assertFalse(movement.isRecovering());
    }

    @Test
    public void prepareForRecoveryCancelsQueuedActionsBeforeMovingAway() {
        FakeActionQueueControls actionQueueControls = new FakeActionQueueControls();
        SlopeAwareMovement movement = new SlopeAwareMovement(new FakeClimbControls(true), actionQueueControls);

        movement.prepareForRecoveryMove();

        assertEquals(1, actionQueueControls.cancelCalls);
    }

    @Test
    public void stepsForNeverJumpsFurtherThanMaxStepLength() {
        float[] distances = {0.1f, 0.8f, 0.81f, 3.9f, 4f, 4.1f, 7.99f, 16f, 40.3f, 100f};
        for (float distance : distances) {
            int steps = SlopeAwareMovement.stepsFor(distance, 1);
            assertTrue("distance " + distance, distance / steps <= SlopeAwareMovement.MAX_STEP_LENGTH + 1e-4f);
        }
    }

    @Test
    public void stepsForNeverGoesBelowMinimumSteps() {
        assertEquals(5, SlopeAwareMovement.stepsFor(0f, 5));
        assertEquals(5, SlopeAwareMovement.stepsFor(1f, 5));
        assertEquals(5, SlopeAwareMovement.stepsFor(4f, 5));
        assertEquals(7, SlopeAwareMovement.stepsFor(5.5f, 5));
        assertEquals(20, SlopeAwareMovement.stepsFor(16f, 5));
    }

    private static class FakeClimbControls implements SlopeAwareMovement.ClimbControls {
        private boolean climbing;
        private int toggles;

        private FakeClimbControls(boolean climbing) {
            this.climbing = climbing;
        }

        @Override
        public boolean isClimbing() {
            return climbing;
        }

        @Override
        public void toggleClimbing() {
            climbing = !climbing;
            toggles++;
        }
    }

    private static class FakeActionQueueControls implements SlopeAwareMovement.ActionQueueControls {
        private int cancelCalls;

        @Override
        public void cancelQueuedActions() {
            cancelCalls++;
        }
    }

    @Test
    public void nearestSafeSpotIsTheCentreOfTheClosestFlatTile() {
        // flat everywhere except a steep wall around x = 40
        SlopeAwareMovement.HeightProvider heights = (x, y) -> x >= 40f ? 100f : 0f;

        float[] spot = SlopeAwareMovement.nearestSafeSpot(30f, 30f, heights);

        assertEquals(30f, spot[0], 2.01f);
        assertEquals(30f, spot[1], 2.01f);
    }

    @Test
    public void nearestSafeSpotSkipsSteepTiles() {
        // everything within the search area is a steep ramp
        SlopeAwareMovement.HeightProvider heights = (x, y) -> x * 10f;

        assertNull(SlopeAwareMovement.nearestSafeSpot(30f, 30f, heights));
    }

    @Test
    public void retargetRecoveryMovesTheRetreatSpotButKeepsTheWorkSpot() {
        SlopeAwareMovement movement = new SlopeAwareMovement();
        movement.markRecovery(10f, 20f, 15f, 25f);

        movement.retargetRecovery(50f, 60f);

        assertEquals(50f, movement.getRecoveryX(), 0f);
        assertEquals(60f, movement.getRecoveryY(), 0f);
        assertEquals(15f, movement.getWorkX(), 0f);
        assertEquals(25f, movement.getWorkY(), 0f);
    }
}
