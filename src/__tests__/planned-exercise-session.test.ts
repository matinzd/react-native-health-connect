import { ExercisePhase, ExerciseType } from '../constants';
import type { EnergyResult, ExerciseCompletionGoal } from '../types/base.types';
import type { PlannedExerciseSessionRecord } from '../types/records.types';
import type { RecordResult } from '../types/results.types';

type PlannedResult = RecordResult<'PlannedExerciseSession'>;
type GoalResult =
  PlannedResult['blocks'][number]['steps'][number]['completionGoal'];

// The type assertions in this file run in `yarn typecheck`.
describe('PlannedExerciseSession types', () => {
  it('types goals and targets as discriminated unions', () => {
    const record: PlannedExerciseSessionRecord = {
      recordType: 'PlannedExerciseSession',
      startTime: '2026-01-01T08:00:00Z',
      endTime: '2026-01-01T09:00:00Z',
      exerciseType: ExerciseType.RUNNING,
      title: 'Intervals',
      blocks: [
        {
          repetitions: 4,
          steps: [
            {
              exerciseType: ExerciseType.RUNNING,
              exercisePhase: ExercisePhase.ACTIVE,
              completionGoal: {
                type: 'distance',
                distance: { value: 400, unit: 'meters' },
              },
              performanceTargets: [
                { type: 'heartRate', minHeartRate: 150, maxHeartRate: 170 },
                { type: 'amrap' },
              ],
            },
            {
              exerciseType: ExerciseType.RUNNING,
              exercisePhase: ExercisePhase.REST,
              completionGoal: { type: 'duration', duration: { inSeconds: 90 } },
            },
          ],
        },
      ],
    };

    const energy: EnergyResult = {
      inCalories: 300000,
      inJoules: 1255200,
      inKilocalories: 300,
      inKilojoules: 1255.2,
    };
    const goal: GoalResult = {
      type: 'totalCaloriesBurned',
      totalCalories: energy,
    };
    const calories =
      goal.type === 'totalCaloriesBurned' ? goal.totalCalories : null;

    expect(record.blocks[0]?.steps).toHaveLength(2);
    expect(calories?.inKilocalories).toBe(300);
    expect(ExercisePhase.RECOVERY).toBe(5);
  });
});

// @ts-expect-error a distance goal needs a distance
export const missingField: ExerciseCompletionGoal = { type: 'distance' };

export const wrongUnit: ExerciseCompletionGoal = {
  type: 'activeCaloriesBurned',
  // @ts-expect-error write-side goals take { value, unit }, not the result shape
  activeCalories: { inKilocalories: 200 },
};
