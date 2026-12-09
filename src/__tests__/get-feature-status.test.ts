import { Platform } from 'react-native';

const mockGetFeatureStatus = jest.fn();
jest.mock('../NativeHealthConnect', () => ({
  __esModule: true,
  default: { getFeatureStatus: mockGetFeatureStatus },
}));

// index.tsx picks the native module with Platform.select when it loads.
jest.spyOn(Platform, 'select').mockImplementation((spec: any) => spec.android);
const { getFeatureStatus, FeatureStatus, HealthConnectFeature } =
  require('../index') as typeof import('../index');

describe('getFeatureStatus', () => {
  beforeEach(() => mockGetFeatureStatus.mockReset());

  it('resolves the status Health Connect reports for the feature', async () => {
    mockGetFeatureStatus.mockResolvedValue(FeatureStatus.AVAILABLE);
    await expect(
      getFeatureStatus(HealthConnectFeature.READ_HEALTH_DATA_IN_BACKGROUND)
    ).resolves.toBe(FeatureStatus.AVAILABLE);
    expect(mockGetFeatureStatus).toHaveBeenCalledWith(1);
  });
});
