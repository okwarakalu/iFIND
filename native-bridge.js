const { IfindAlive } = window.Capacitor.Plugins;

window.iFindSetup = {
  check: () => IfindAlive.getAliveStatus(),
  location: () => IfindAlive.requestAlivePermissions({ stage: "foreground" }),
  background: () => IfindAlive.requestAlivePermissions({ stage: "background" }),
  notifications: () => IfindAlive.requestAlivePermissions({ stage: "foreground" }),
  battery: () => IfindAlive.requestBatteryUnrestricted(),
  powerPage: () => IfindAlive.openPowerPage()
};
