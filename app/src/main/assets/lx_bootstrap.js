(function () {
  var native = globalThis.__rsNative;
  var pending = {};
  var nextId = 1;

  function bytesFrom(value, encoding) {
    if (value == null) return [];
    if (typeof value === 'string') {
      var b64 = native.strToB64(value, encoding || 'utf8');
      return b64ToBytes(b64);
    }
    if (value instanceof Uint8Array) return Array.prototype.slice.call(value);
    if (Array.isArray(value)) return value.slice();
    if (value && value.__bytes) return value.__bytes.slice();
    if (value && typeof value.length === 'number') {
      var out = [];
      for (var i = 0; i < value.length; i++) out.push(value[i] & 255);
      return out;
    }
    return [];
  }

  function b64ToBytes(b64) {
    var bin = native.b64ToBin(b64 || '');
    var out = [];
    for (var i = 0; i < bin.length; i++) out.push(bin.charCodeAt(i) & 255);
    return out;
  }

  function bytesToB64(bytes) {
    var s = '';
    for (var i = 0; i < bytes.length; i++) s += String.fromCharCode(bytes[i] & 255);
    return native.binToB64(s);
  }

  function wrap(bytes) {
    var arr = bytes.slice();
    arr.toString = function (fmt) {
      return native.bytesToStr(bytesToB64(arr), fmt || 'utf8');
    };
    arr.__bytes = arr;
    return arr;
  }

  function bufferArg(value) {
    return bytesToB64(bytesFrom(value));
  }

  var EVENT_NAMES = Object.freeze({
    request: 'request',
    inited: 'inited',
    updateAlert: 'updateAlert',
  });

  var handler = null;
  var inited = false;

  var lx = {
    EVENT_NAMES: EVENT_NAMES,
    version: '2.0.0',
    env: 'mobile',
    currentScriptInfo: globalThis.__rsScriptInfo || {},
    request: function (url, options, callback) {
      var id = nextId++;
      var opts = options || {};
      pending[id] = callback;
      native.http(id, String(url), JSON.stringify({
        method: opts.method || 'get',
        headers: opts.headers || {},
        body: opts.body == null ? null : opts.body,
        form: opts.form == null ? null : opts.form,
        formData: opts.formData == null ? null : opts.formData,
        timeout: opts.timeout || 0,
      }));
      return function () {
        delete pending[id];
        native.cancel(id);
      };
    },
    on: function (eventName, fn) {
      if (eventName !== EVENT_NAMES.request) {
        return Promise.reject(new Error('The event is not supported: ' + eventName));
      }
      handler = fn;
      globalThis.__rsHandler = fn;
      return Promise.resolve();
    },
    send: function (eventName, data) {
      if (eventName === EVENT_NAMES.inited) {
        if (inited) return Promise.reject(new Error('Script is inited'));
        inited = true;
        native.onInited(JSON.stringify(data || {}));
        return Promise.resolve();
      }
      if (eventName === EVENT_NAMES.updateAlert) {
        native.onUpdateAlert(JSON.stringify(data || {}));
        return Promise.resolve();
      }
      return Promise.reject(new Error('The event is not supported: ' + eventName));
    },
    utils: {
      buffer: {
        from: function (value, encoding) {
          return wrap(bytesFrom(value, encoding));
        },
        bufToString: function (buf, format) {
          return native.bytesToStr(bufferArg(buf), format || 'utf8');
        },
      },
      crypto: {
        md5: function (str) {
          return native.md5(String(str));
        },
        randomBytes: function (size) {
          return wrap(b64ToBytes(native.randomBytes(size | 0)));
        },
        aesEncrypt: function (buffer, mode, key, iv) {
          return wrap(b64ToBytes(native.aesEncrypt(bufferArg(buffer), String(mode), bufferArg(key), iv ? bufferArg(iv) : '')));
        },
        rsaEncrypt: function (buffer, key) {
          return wrap(b64ToBytes(native.rsaEncrypt(bufferArg(buffer), String(key))));
        },
      },
      zlib: {
        inflate: function (buf) {
          return Promise.resolve(wrap(b64ToBytes(native.inflate(bufferArg(buf)))));
        },
        deflate: function (buf) {
          return Promise.resolve(wrap(b64ToBytes(native.deflate(bufferArg(buf)))));
        },
      },
    },
  };

  globalThis.lx = lx;
  globalThis.__rsDispatchHttp = function (id, err, respJson) {
    var cb = pending[id];
    delete pending[id];
    if (!cb) return;
    if (err) {
      cb(new Error(String(err)), null, null);
      return;
    }
    var resp = JSON.parse(respJson);
    cb(null, resp, resp.body);
  };
  globalThis.__rsInvoke = function (payloadJson) {
    if (!handler) return Promise.reject(new Error('source is not inited'));
    return Promise.resolve(handler.call(lx, JSON.parse(payloadJson)));
  };
})();
