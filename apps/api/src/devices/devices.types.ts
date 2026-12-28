/** Payload JWT milik device anak (ditandatangani dengan JWT_DEVICE_SECRET). */
export interface DevicePayload {
  sub: string; // child device id
  type: 'device';
}

/** Objek yang di-attach ke request.user oleh DeviceJwtStrategy. */
export interface DeviceUser {
  fetchCommands?: boolean;
  deviceId: string;
  parentUserId: string;
}
