/**
 * BLE Manager — Kết nối thực tế tới ESP32-S3 (HONDA AB125 Lor / v3.0)
 * - Hỗ trợ đồng thời Capacitor BluetoothLe plugin (Android/iOS) & Web Bluetooth (Chrome/Edge)
 * - Giải mã gói 32-byte Super Telemetry (tương thích ngược 21B, 20B và 12B) từ AirBlade_Dashboard.ino
 * - Nhận mã lỗi OBD-II / Honda-72 thật qua CHAR_UUID_DTC
 * - Đồng bộ cấu hình 2 chiều (READ/NOTIFY JSON) qua CHAR_UUID_CONTROL
 */
(function () {
    const SERVICE_UUID   = '4fafc201-1fb5-459e-8fcc-c5c9c331914b';
    const CHAR_TELEMETRY = 'beb5483e-36e1-4688-b7f5-ea07361b26a8';
    const CHAR_DTC       = 'd7e8f9a0-1b2c-4d3e-8f4a-5b6c7d8e9f0a';
    const CHAR_CONTROL   = 'aab1c2d3-e4f5-4a6b-8c7d-1e2f3a4b5c6d';
    const CHAR_AUDIO     = 'b2c3d4e5-f6a7-4b8c-9d0e-1f2a3b4c5d6e';
    const STORAGE_KEY    = 'ble_device_id';

    function hexToDataView(hex) {
        if (typeof hex !== 'string' || hex.length === 0) return new DataView(new ArrayBuffer(0));
        const clean = hex.replace(/\s+/g, '');
        const bytes = new Uint8Array(clean.length / 2);
        for (let i = 0; i < bytes.length; i++) {
            bytes[i] = parseInt(clean.substr(i * 2, 2), 16);
        }
        return new DataView(bytes.buffer);
    }

    function bytesToHex(bytes) {
        return Array.from(bytes).map(b => b.toString(16).padStart(2, '0')).join('');
    }

    function withTimeout(promise, ms, label) {
        return Promise.race([
            promise,
            new Promise((_, reject) => setTimeout(() => reject(new Error(`${label} timeout sau ${ms}ms`)), ms))
        ]);
    }

    const BLEManager = {
        deviceId: null,
        _statusCb: null,
        _connecting: false,
        _webDevice: null,
        _webControlChar: null,
        _webAudioChar: null,

        isCapacitorAvailable() {
            return !!(window.Capacitor && Capacitor.Plugins && Capacitor.Plugins.BluetoothLe);
        },

        isWebBleAvailable() {
            return !!(navigator && navigator.bluetooth);
        },

        isAvailable() {
            return this.isCapacitorAvailable() || this.isWebBleAvailable();
        },

        _plugin() {
            return Capacitor.Plugins.BluetoothLe;
        },

        _setStatus(status, extra) {
            if (this._statusCb) {
                try { this._statusCb(status, extra); } catch (e) {}
            }
            window.dispatchEvent(new CustomEvent('ble_status', { detail: { status, extra } }));
        },

        onStatus(cb) {
            this._statusCb = cb;
        },

        // Giải mã gói 32-byte / 21-byte / 20-byte / 12-byte từ AirBlade_Dashboard.ino
        _handleTelemetryDataView(dv) {
            if (!dv || dv.byteLength < 12) return;

            let valid32 = false;
            let valid20 = false;

            if (dv.byteLength >= 32) {
                let crc32 = 0;
                for (let i = 0; i < 31; i++) crc32 ^= dv.getUint8(i);
                valid32 = (crc32 === dv.getUint8(31));
            }
            if (dv.byteLength >= 20) {
                let crc20 = 0;
                for (let i = 0; i < 19; i++) crc20 ^= dv.getUint8(i);
                valid20 = (crc20 === dv.getUint8(19));
            }

            let crc12 = 0;
            for (let i = 0; i < 11; i++) crc12 ^= dv.getUint8(i);
            const valid12 = (crc12 === dv.getUint8(11));

            if (!valid32 && !valid20 && !valid12) return;

            const rpm   = dv.getUint16(0, false);
            const speed = dv.getUint8(2);
            const ect   = dv.getInt8(3);
            const tps   = dv.getUint8(4);
            const volt  = dv.getUint16(5, false) / 100.0;
            const iat   = dv.getInt8(7);
            const o2    = dv.getUint16(8, false) / 100.0;
            const flags = dv.getUint8(10);

            const ecuConnected  = Boolean(flags & 0x01);
            const dtcPresent    = Boolean(flags & 0x02);
            const wifiOtaActive = Boolean(flags & 0x04);

            let ignitionTiming = Math.round(10 + (tps / 100) * 18);
            let injectorTi     = Math.round(1700 + (tps / 100) * 2000);
            let switches       = 0;
            let runTime        = 0;
            let engineLoad     = Math.round(15 + (tps / 100) * 75);
            let mapKpa         = Math.round(28 + (tps / 100) * 55);
            let fwVersion      = 10;

            let stft           = 0;
            let ltft           = 0;
            let baro           = 101;
            let fuelSysStatus  = 0;
            let healthFlags    = 0;
            let tripPeakRpm    = 0;
            let tripMaxSpeed   = 0;
            let tripMaxEct     = 0;

            if (dv.byteLength >= 20 && (valid20 || valid32)) {
                ignitionTiming = dv.getInt8(12);
                injectorTi     = dv.getUint16(13, false);
                switches       = dv.getUint8(15);
                runTime        = dv.getUint16(16, false);
                engineLoad     = dv.getUint8(18);
                if (dv.byteLength >= 21 && dv.getUint8(20) > 0) {
                    fwVersion = dv.getUint8(20);
                }
            }

            if (dv.byteLength >= 32 && valid32) {
                mapKpa        = dv.getUint8(21);
                stft          = dv.getInt8(22);
                ltft          = dv.getInt8(23);
                baro          = dv.getUint8(24);
                fuelSysStatus = dv.getUint8(25);
                healthFlags   = dv.getUint8(26);
                tripPeakRpm   = dv.getUint16(27, false);
                tripMaxSpeed  = dv.getUint8(29);
                tripMaxEct    = dv.getInt8(30);
            }

            const sideStandDown    = Boolean(switches & 0x01);
            const brakeActive      = Boolean(switches & 0x02);
            const starterActive    = Boolean(switches & 0x04);
            const idlingStopSwitch = Boolean(switches & 0x08);
            const idlingStopActive = Boolean(switches & 0x10);
            const bankAngleWarn    = Boolean(switches & 0x20);
            const stealthMode      = Boolean(healthFlags & 0x01);
            const honda72Active    = Boolean(healthFlags & 0x40);

            if (typeof window.ECUData !== 'undefined') {
                ECUData.isConnected      = true;
                ECUData.ecuConnected     = ecuConnected;
                ECUData.dtcPresent       = dtcPresent;
                ECUData.rpm              = rpm;
                ECUData.speed            = speed;
                ECUData.ect              = ect;
                ECUData.tps              = tps;
                ECUData.battery          = volt;
                ECUData.iat              = iat;
                ECUData.o2Voltage        = o2;
                ECUData.map              = mapKpa;
                ECUData.ignitionTiming   = ignitionTiming;
                ECUData.injectorTi       = injectorTi;
                ECUData.injectorPulse    = injectorTi / 1000.0;
                ECUData.engineLoad       = engineLoad;
                ECUData.runTime          = runTime;
                ECUData.switches         = switches;
                ECUData.sideStandDown    = sideStandDown;
                ECUData.brakeActive      = brakeActive;
                ECUData.starterActive    = starterActive;
                ECUData.idlingStopSwitch = idlingStopSwitch;
                ECUData.idlingStopActive = idlingStopActive;
                ECUData.bankAngleWarn    = bankAngleWarn;
                ECUData.fwVersion        = fwVersion;
                ECUData.wifiOtaActive    = wifiOtaActive;
                ECUData.stft             = stft;
                ECUData.ltft             = ltft;
                ECUData.baro             = baro;
                ECUData.fuelSysStatus    = fuelSysStatus;
                ECUData.healthFlags      = healthFlags;
                ECUData.stealthMode      = stealthMode;
                ECUData.honda72Active    = honda72Active;
                ECUData.tripPeakRpm      = tripPeakRpm;
                ECUData.tripMaxSpeed     = tripMaxSpeed;
                ECUData.tripMaxEct       = tripMaxEct;
            }

            if (typeof window.ECUController !== 'undefined') {
                ECUController.updateComputed();
            }

            if (window.TripTracker && TripTracker.isRecording()) {
                TripTracker.addECUData(speed, rpm, ect, tps, volt);
            }

            window.dispatchEvent(new CustomEvent('ble_telemetry', {
                detail: {
                    rpm, speed, ect, tps, volt, iat, o2,
                    map: mapKpa, ignitionTiming, injectorTi, engineLoad, runTime,
                    switches, sideStandDown, brakeActive, idlingStopActive,
                    ecuConnected, dtcPresent, fwVersion, wifiOtaActive,
                    stft, ltft, baro, fuelSysStatus, healthFlags,
                    stealthMode, honda72Active, tripPeakRpm, tripMaxSpeed, tripMaxEct,
                    rawDataView: dv
                }
            }));
        },

        _handleDtcDataView(dv) {
            if (!dv) return;
            try {
                const str = new TextDecoder().decode(dv.buffer).trim();
                const codes = str ? str.split(',').map(s => s.trim()).filter(Boolean) : [];
                if (typeof window.ECUData !== 'undefined') {
                    ECUData.dtc = codes;
                    ECUData.dtcPresent = codes.length > 0;
                }
                window.dispatchEvent(new CustomEvent('ecu_dtc', { detail: { codes, raw: str } }));
            } catch (e) {}
        },

        _handleControlDataView(dv) {
            if (!dv || dv.byteLength < 2) return;
            try {
                const text = new TextDecoder().decode(dv.buffer).trim();
                if (!text.startsWith('{')) return;
                const cfg = JSON.parse(text);
                if (typeof window.ECUData !== 'undefined') {
                    ECUData.espConfig = cfg;
                    if (typeof cfg.fw === 'number') ECUData.fwVersion = cfg.fw;
                }
                window.dispatchEvent(new CustomEvent('esp_config', { detail: cfg }));
            } catch (e) {}
        },

        // Quét và ghép nối thiết bị mới
        async scanAndConnect() {
            if (this.isCapacitorAvailable()) {
                const ble = this._plugin();
                await ble.initialize();
                this._setStatus('scanning');
                const device = await ble.requestDevice({
                    services: [SERVICE_UUID],
                    optionalServices: [SERVICE_UUID]
                });
                this.deviceId = device.deviceId;
                localStorage.setItem(STORAGE_KEY, this.deviceId);
                await this._connectAndSubscribeCapacitor();
                return device;
            }

            if (this.isWebBleAvailable()) {
                this._setStatus('scanning');
                const device = await navigator.bluetooth.requestDevice({
                    filters: [
                        { services: [SERVICE_UUID] },
                        { namePrefix: 'Honda' },
                        { namePrefix: 'HONDA' },
                        { namePrefix: 'AirBlade' }
                    ],
                    optionalServices: [SERVICE_UUID]
                });
                this._webDevice = device;
                this.deviceId = device.id || device.name || 'WEB_BLE';
                await this._connectAndSubscribeWeb(device);
                return device;
            }

            throw new Error('Thiết bị không hỗ trợ Bluetooth LE');
        },

        async tryReconnectSaved() {
            if (!this.isCapacitorAvailable()) return false;
            if (localStorage.getItem('auto_connect') === 'false') return false;
            const saved = localStorage.getItem(STORAGE_KEY);
            if (!saved) return false;
            this.deviceId = saved;
            try {
                await this._plugin().initialize();
                await this._connectAndSubscribeCapacitor();
                return true;
            } catch (e) {
                console.warn('[BLE] Reconnect thất bại:', e && e.message);
                this._setStatus('disconnected', e && e.message);
                return false;
            }
        },

        async _connectAndSubscribeCapacitor() {
            if (this._connecting) return;
            this._connecting = true;
            try {
                await this._doConnectAndSubscribeCapacitor();
            } finally {
                this._connecting = false;
            }
        },

        async _doConnectAndSubscribeCapacitor() {
            const ble = this._plugin();
            const deviceId = this.deviceId;

            await ble.addListener(`disconnected|${deviceId}`, () => {
                if (typeof window.ECUData !== 'undefined') ECUData.isConnected = false;
                this._setStatus('disconnected');
                setTimeout(() => {
                    this._connectAndSubscribeCapacitor().catch(() => {
                        this._setStatus('disconnected');
                    });
                }, 3000);
            });

            let alreadyConnected = false;
            try {
                const result = await withTimeout(ble.getConnectedDevices({ services: [SERVICE_UUID] }), 3000, 'getConnectedDevices');
                const devices = (result && result.devices) || [];
                alreadyConnected = devices.some(d => d.deviceId === deviceId);
            } catch (e) {}

            if (!alreadyConnected) {
                this._setStatus('connecting');
                await withTimeout(ble.connect({ deviceId }), 10000, 'connect');
            }

            try {
                await withTimeout(ble.discoverServices({ deviceId }), 5000, 'discoverServices');
            } catch (e) {}

            if (typeof window.ECUData !== 'undefined') ECUData.isConnected = true;
            if (typeof window.ECUController !== 'undefined' && ECUController.stopMockData) {
                ECUController.stopMockData();
            }
            this._setStatus('connected');

            await this._subscribeCapacitor(CHAR_TELEMETRY, (dv) => this._handleTelemetryDataView(dv));
            await this._subscribeCapacitor(CHAR_DTC, (dv) => this._handleDtcDataView(dv));
            await this._subscribeCapacitor(CHAR_CONTROL, (dv) => this._handleControlDataView(dv));
            setTimeout(() => { this.readEspConfig().catch(() => {}); }, 350);
        },

        async _subscribeCapacitor(charUuid, handler) {
            const ble = this._plugin();
            const deviceId = this.deviceId;
            const key = `notification|${deviceId}|${SERVICE_UUID}|${charUuid}`;
            try {
                await ble.addListener(key, (event) => {
                    const dv = hexToDataView(event && event.value);
                    handler(dv);
                });
                await ble.startNotifications({ deviceId, service: SERVICE_UUID, characteristic: charUuid });
            } catch (e) {
                console.warn(`[BLE] Không subscribe được ${charUuid}:`, e && e.message);
            }
        },

        async _connectAndSubscribeWeb(device) {
            this._setStatus('connecting');
            device.addEventListener('gattserverdisconnected', () => {
                if (typeof window.ECUData !== 'undefined') ECUData.isConnected = false;
                this._setStatus('disconnected');
            });

            const server = await device.gatt.connect();
            const service = await server.getPrimaryService(SERVICE_UUID);

            const teleChar = await service.getCharacteristic(CHAR_TELEMETRY);
            await teleChar.startNotifications();
            teleChar.addEventListener('characteristicvaluechanged', (e) => {
                this._handleTelemetryDataView(e.target.value);
            });

            try {
                const dtcChar = await service.getCharacteristic(CHAR_DTC);
                await dtcChar.startNotifications();
                dtcChar.addEventListener('characteristicvaluechanged', (e) => {
                    this._handleDtcDataView(e.target.value);
                });
            } catch (e) {}

            try {
                this._webControlChar = await service.getCharacteristic(CHAR_CONTROL);
                if (this._webControlChar.properties && this._webControlChar.properties.notify) {
                    await this._webControlChar.startNotifications();
                    this._webControlChar.addEventListener('characteristicvaluechanged', (e) => {
                        this._handleControlDataView(e.target.value);
                    });
                }
            } catch (e) {}

            try {
                this._webAudioChar = await service.getCharacteristic(CHAR_AUDIO);
            } catch (e) {}

            if (typeof window.ECUData !== 'undefined') ECUData.isConnected = true;
            if (typeof window.ECUController !== 'undefined' && ECUController.stopMockData) {
                ECUController.stopMockData();
            }
            this._setStatus('connected');
            setTimeout(() => { this.readEspConfig().catch(() => {}); }, 350);
        },

        async readEspConfig() {
            if (this._webControlChar && this._webControlChar.properties && this._webControlChar.properties.read) {
                const dv = await this._webControlChar.readValue();
                this._handleControlDataView(dv);
                return window.ECUData ? window.ECUData.espConfig : null;
            }
            if (this.isCapacitorAvailable() && this.deviceId) {
                const res = await this._plugin().read({
                    deviceId: this.deviceId,
                    service: SERVICE_UUID,
                    characteristic: CHAR_CONTROL
                });
                if (res && res.value) {
                    this._handleControlDataView(hexToDataView(res.value));
                }
                return window.ECUData ? window.ECUData.espConfig : null;
            }
            return null;
        },

        async sendControlCommand(bytesArray) {
            const uint8 = bytesArray instanceof Uint8Array ? bytesArray : new Uint8Array(bytesArray);
            if (this._webControlChar) {
                await this._webControlChar.writeValue(uint8);
                return true;
            }
            if (this.isCapacitorAvailable() && this.deviceId) {
                await this._plugin().write({
                    deviceId: this.deviceId,
                    service: SERVICE_UUID,
                    characteristic: CHAR_CONTROL,
                    value: bytesToHex(uint8)
                });
                return true;
            }
            return false;
        },

        async _writeAudioChunk(chunk) {
            if (this._webAudioChar) {
                await this._webAudioChar.writeValue(chunk);
            } else if (this.isCapacitorAvailable() && this.deviceId) {
                await this._plugin().write({
                    deviceId: this.deviceId,
                    service: SERVICE_UUID,
                    characteristic: CHAR_AUDIO,
                    value: bytesToHex(chunk)
                });
            } else {
                throw new Error('Chua ket noi BLE');
            }
        },

        async clearDTC() { return this.sendControlCommand([0x44]); },
        async triggerC4Audio() { return this.sendControlCommand([0x43]); },
        async setSoundFlags(flagsByte) { return this.sendControlCommand([0x53, flagsByte & 0xFF]); },
        async selectBootTrack(id) { return this.sendControlCommand([0x42, id & 0xFF]); },
        async selectWarnTrack(id) { return this.sendControlCommand([0x57, id & 0xFF]); },
        async playTrack(id) { return this.sendControlCommand([0x50, id & 0xFF]); },
        async setVolume(idx) { return this.sendControlCommand([0x56, idx & 0xFF]); },
        async setDspProfile(profileIdx) { return this.sendControlCommand([0x46, profileIdx & 0xFF]); },
        async setStealthMode(enabled) { return this.sendControlCommand([0x4D, enabled ? 1 : 0]); },
        async resetTripPeaks() { return this.sendControlCommand([0x52]); },
        async requestConfig() { return this.sendControlCommand([0x51]); },
        async deleteWavSlot(slotId) { return this.sendControlCommand([0x4B, slotId & 0xFF]); },

        async setThresholds({ shiftRpm, speedKmh, ectC, voltLow10, voltHigh10 }) {
            const s = Math.max(5000, Math.min(14000, Math.round(shiftRpm || 9000)));
            return this.sendControlCommand([
                0x54,
                (s >> 8) & 0xFF,
                s & 0xFF,
                Math.max(40, Math.min(160, Math.round(speedKmh || 80))),
                Math.max(85, Math.min(125, Math.round(ectC || 105))),
                Math.max(105, Math.min(124, Math.round(voltLow10 || 118))),
                Math.max(145, Math.min(165, Math.round(voltHigh10 || 152)))
            ]);
        },

        async setBleName(name) {
            const enc = new TextEncoder().encode((name || '').trim()).slice(0, 24);
            if (!enc.length) return false;
            const payload = new Uint8Array(1 + enc.length);
            payload[0] = 0x4E;
            payload.set(enc, 1);
            return this.sendControlCommand(payload);
        },

        async uploadCustomWav(arrayBuffer, slotId, onProgress) {
            const bytes = new Uint8Array(arrayBuffer);
            if (bytes.length < 44 || bytes.length > 1048576) {
                throw new Error('File WAV phai tu 44 bytes den 1 MB');
            }
            const total = bytes.length;
            const slot = Math.max(0, Math.min(2, Number(slotId) || 0));
            await this.sendControlCommand([
                0x55,
                total & 0xFF,
                (total >> 8) & 0xFF,
                (total >> 16) & 0xFF,
                (total >> 24) & 0xFF,
                slot
            ]);
            await new Promise(r => setTimeout(r, 80));
            const chunkSize = 480;
            for (let offset = 0; offset < total; offset += chunkSize) {
                const chunk = bytes.slice(offset, Math.min(offset + chunkSize, total));
                await this._writeAudioChunk(chunk);
                if (onProgress) onProgress(Math.min(1, (offset + chunk.length) / total));
            }
            await this.sendControlCommand([0x45]);
            return true;
        },

        async toggleWifiOta(enable) {
            if (typeof enable === 'boolean') {
                return this.sendControlCommand([0x59, enable ? 1 : 0]);
            }
            return this.sendControlCommand([0x59]);
        },

        async uploadOtaFirmware(arrayBuffer, onProgress) {
            const bytes = new Uint8Array(arrayBuffer);
            if (bytes.length < 65536 || bytes[0] !== 0xE9) {
                throw new Error('File .bin khong hop le (Thieu magic byte 0xE9 cua ESP32)');
            }
            const total = bytes.length;
            await this.sendControlCommand([
                0x4F,
                total & 0xFF,
                (total >> 8) & 0xFF,
                (total >> 16) & 0xFF,
                (total >> 24) & 0xFF
            ]);
            await new Promise(r => setTimeout(r, 80));
            const chunkSize = 480;
            for (let offset = 0; offset < total; offset += chunkSize) {
                const chunk = bytes.slice(offset, Math.min(offset + chunkSize, total));
                await this._writeAudioChunk(chunk);
                if (onProgress) onProgress(Math.min(1, (offset + chunk.length) / total));
            }
            await this.sendControlCommand([0x5A]);
            return true;
        },

        async disconnect() {
            if (this._webDevice && this._webDevice.gatt && this._webDevice.gatt.connected) {
                try { this._webDevice.gatt.disconnect(); } catch (e) {}
            }
            if (this.deviceId && this.isCapacitorAvailable()) {
                try { await this._plugin().disconnect({ deviceId: this.deviceId }); } catch (e) {}
            }
            if (typeof window.ECUData !== 'undefined') ECUData.isConnected = false;
            this._setStatus('disconnected');
        },

        forget() {
            localStorage.removeItem(STORAGE_KEY);
            this.deviceId = null;
        }
    };

    window.BLEManager = BLEManager;

    document.addEventListener('DOMContentLoaded', () => {
        BLEManager.tryReconnectSaved();
    });
})();
