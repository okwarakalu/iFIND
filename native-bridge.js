// iFIND native-bridge.js — LIVE
// Web/PWA: iFindSetup and iFindAlive stay null, pages use web fallback.
// Installed app: Capacitor IfindAlive plugin is exposed safely.
(function(){
  var plugin = null;
  try {
    plugin = (window.Capacitor &&
              window.Capacitor.Plugins &&
              window.Capacitor.Plugins.IfindAlive) || null;
  } catch(e){ plugin = null; }

  window.iFindIsNative = !!plugin;

  if(!plugin){
    window.iFindSetup = null;
    window.iFindAlive = null;
    return;
  }

  function safe(promise){
    return Promise.resolve(promise).catch(function(err){
      return { ok:false, error:String(err && err.message || err || 'Native error') };
    });
  }  window.iFindSetup = {
    check: function(){
      return safe(plugin.getAliveStatus());
    },
    location: function(){
      return safe(plugin.requestAlivePermissions({ stage: 'foreground' }));
    },
    background: function(){
      return safe(plugin.requestAlivePermissions({ stage: 'background' }));
    },
    notifications: function(){
      return safe(plugin.requestAlivePermissions({ stage: 'foreground' }));
    },
    battery: function(){
      return safe(plugin.requestBatteryUnrestricted());
    },
    powerPage: function(){
      return safe(plugin.openPowerPage());
    }
  };  window.iFindAlive = {
    start: function(icode, phoneType){
      if(!icode) return Promise.resolve({ ok:false, error:'Missing iCODE' });
      return safe(plugin.startAlive({
        icode: String(icode),
        phoneType: String(phoneType || '')
      }));
    },
    stop: function(){
      return safe(plugin.stopAlive());
    },
    status: function(){
      return safe(plugin.getAliveStatus());
    }
  };

  // LIVE auto-update check, no localStorage.
  // Server file version.json: {"version":"1.0.1","force":false,"notes":"..."}
  window.iFindCheckUpdate = function(currentVersion){
    return fetch('version.json?ts=' + Date.now(), { cache:'no-store' })
      .then(function(r){ return r.ok ? r.json() : null; })
      .then(function(v){
        if(!v || !v.version) return { update:false };
        return {
          update: String(v.version) !== String(currentVersion || ''),
          version: v.version,
          force: !!v.force,
          notes: v.notes || '',
          url: v.url || ''
        };
      })
      .catch(function(){ return { update:false }; });
  };
})();
