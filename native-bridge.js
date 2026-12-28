const { SetupGuardian } = window.Capacitor.Plugins;

window.iFindSetup = {
  check: () => SetupGuardian.check(),
  location: () => SetupGuardian.requestLocation(),
  background: () => SetupGuardian.requestBackgroundLocation(),
  notifications: () => SetupGuardian.requestNotifications(),
  battery: () => SetupGuardian.requestBattery(),
  powerPage: () => SetupGuardian.openPowerPage()
};
