import { Platform } from 'react-native';

const mockInsertRecords = jest.fn();
jest.mock('../NativeHealthConnect', () => ({
  __esModule: true,
  default: { insertRecords: mockInsertRecords },
}));

// index.tsx picks the native module with Platform.select when it loads.
jest.spyOn(Platform, 'select').mockImplementation((spec: any) => spec.android);
const { insertRecords } = require('../index') as typeof import('../index');

const steps = {
  recordType: 'Steps',
  count: 100,
  startTime: '2026-01-01T00:00:00Z',
  endTime: '2026-01-01T01:00:00Z',
} as const;

const weight = {
  recordType: 'Weight',
  weight: { value: 70, unit: 'kilograms' },
  time: '2026-01-01T00:00:00Z',
} as const;

describe('insertRecords', () => {
  beforeEach(() => mockInsertRecords.mockReset());

  it('resolves an empty array with [] without calling Health Connect', async () => {
    await expect(insertRecords([])).resolves.toEqual([]);
    expect(mockInsertRecords).not.toHaveBeenCalled();
  });

  it('rejects mixed record types with ARGUMENT_VALIDATION_ERROR', async () => {
    await expect(insertRecords([steps, weight])).rejects.toMatchObject({
      code: 'ARGUMENT_VALIDATION_ERROR',
      message: expect.stringContaining('All records must have the same type'),
    });
    expect(mockInsertRecords).not.toHaveBeenCalled();
  });

  it('passes records of one type to Health Connect', async () => {
    mockInsertRecords.mockResolvedValue(['id-1', 'id-2']);
    await expect(insertRecords([steps, steps])).resolves.toEqual([
      'id-1',
      'id-2',
    ]);
    expect(mockInsertRecords).toHaveBeenCalledWith([steps, steps]);
  });
});
