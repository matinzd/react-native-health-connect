export class HealthConnectError extends Error {
  constructor(message: string, method: string, readonly code?: string) {
    super(`HealthConnect.${method}: ${message}`);
  }
}
