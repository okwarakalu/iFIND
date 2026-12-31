// iFIND native-bridge.js — LIVE
(function(){
  var plugin = null;
  try {
    plugin = (window.Capacitor &&
              window.Capacitor.Plugins &&
              window.Capacitor.Plugins.IfindAlive) || null;
  } catch(e){ plugin = null; }

  window.iFindIsNative = !!plugin;

  // Update check works in app and web.
  // Live server: https://ifind-rust.vercel.app/version.json
  window.iFindCheckUpdate = function(currentVersionCode){
    return fetch('https://ifind-rust.vercel.app/version.json?ts=' + Date.now(), { cache:'no-store' })
      .then(function(r){ return r.ok ? r.json() : null; })
      .then(function(v){
        if(!v) return { update:false };
        var latest = Number(v.versionCode || 0);
        var current = Number(currentVersionCode || 0);
        return {
          update: latest > current,
          version: v.versionName || v.version || '',
          versionCode: latest,
          force: !!v.force,
          notes: v.notes || '',
          url: v.url || 'https://ifind-rust.vercel.app/install.html'
        };
      })
      .catch(function(){ return { update:false }; });
  };

  if(!plugin){
    window.iFindSetup = null;
    window.iFindAlive = null;
    return;
  }

  function safe(promise){
    return Promise.resolve(promise).catch(function(err){
      return { ok:false, error:String(err && err.message || err || 'Native error') };
    });
  }

  window.iFindSetup = {
    check: function(){ return safe(plugin.getAliveStatus()); },
    location: function(){ return safe(plugin.requestAlivePermissions({ stage:'foreground' })); },
    background: function(){ return safe(plugin.requestAlivePermissions({ stage:'background' })); },
    notifications: function(){ return safe(plugin.requestAlivePermissions({ stage:'foreground' })); },
    battery: function(){ return safe(plugin.requestBatteryUnrestricted()); },
    powerPage: function(){ return safe(plugin.openPowerPage()); }
  };

  window.iFindAlive = {
    start: function(icode, phoneType){
      if(!icode) return Promise.resolve({ ok:false, error:'Missing iCODE' });
      return safe(plugin.startAlive({ icode:String(icode), phoneType:String(phoneType || '') }));
    },
    stop: function(){ return safe(plugin.stopAlive()); },
    status: function(){ return safe(plugin.getAliveStatus()); }
  };
})();
