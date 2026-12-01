package com.team0.queuecare.platform

import kotlin.js.ExperimentalWasmJsInterop
import kotlin.js.JsAny

@OptIn(ExperimentalWasmJsInterop::class)
actual object BrowserBridge {

    actual fun currentEpochMillis(): Long = jsDateNow().toLong()

    actual fun formatClockTime(epochMs: Long): String = jsFormatClock(epochMs.toDouble())

    actual fun getLocalStorage(key: String): String? = jsGetStorage(key)

    actual fun setLocalStorage(key: String, value: String) {
        jsSetStorage(key, value)
    }

    actual fun removeLocalStorage(key: String) {
        jsRemoveStorage(key)
    }

    actual fun postBroadcast(channelName: String, message: String) {
        jsPostBroadcast(channelName, message)
    }

    actual fun subscribeBroadcast(channelName: String, onMessage: (String) -> Unit): () -> Unit {
        val handle = jsSubscribeBroadcast(channelName, onMessage)
        return {
            if (handle != null) {
                jsCloseBroadcast(handle)
            }
        }
    }

    actual fun isSpeechSupported(): Boolean = jsIsSpeechSupported()

    actual fun speakText(text: String, langTag: String, rate: Float) {
        jsSpeakText(text, langTag, rate.toDouble())
    }

    actual fun stopSpeech() {
        jsStopSpeech()
    }

    actual fun currentHash(): String = jsCurrentHash()

    actual fun setHash(hash: String) {
        jsSetHash(hash)
    }

    actual fun subscribeHashChange(onHash: (String) -> Unit): () -> Unit {
        val handle = jsSubscribeHashChange(onHash)
        return {
            if (handle != null) {
                jsUnsubscribeHashChange(handle)
            }
        }
    }

    actual fun openHashInNewTab(hash: String) {
        jsOpenHashInNewTab(hash)
    }

    actual fun isFullscreenSupported(): Boolean = jsIsFullscreenSupported()

    actual fun isFullscreen(): Boolean = jsIsFullscreen()

    actual fun toggleFullscreen() {
        jsToggleFullscreen()
    }

    actual fun subscribeFullscreenChange(onFullscreenChange: (Boolean) -> Unit): () -> Unit {
        val handle = jsSubscribeFullscreenChange(onFullscreenChange)
        return {
            if (handle != null) {
                jsUnsubscribeFullscreenChange(handle)
            }
        }
    }
}

@OptIn(ExperimentalWasmJsInterop::class)
private fun jsDateNow(): Double = js("Date.now()")

@OptIn(ExperimentalWasmJsInterop::class)
private fun jsFormatClock(epochMs: Double): String = js(
    """
    (() => {
        try {
            const d = new Date(epochMs);
            return d.toLocaleTimeString([], { hour: '2-digit', minute: '2-digit', second: '2-digit', hour12: true });
        } catch (e) {
            return '--:--:--';
        }
    })()
    """
)

@OptIn(ExperimentalWasmJsInterop::class)
private fun jsGetStorage(key: String): String? = js(
    """
    (() => {
        try {
            if (typeof window !== 'undefined' && window.localStorage) {
                return window.localStorage.getItem(key);
            }
        } catch (e) {}
        return null;
    })()
    """
)

@OptIn(ExperimentalWasmJsInterop::class)
private fun jsSetStorage(key: String, value: String): Unit = js(
    """
    (() => {
        try {
            if (typeof window !== 'undefined' && window.localStorage) {
                window.localStorage.setItem(key, value);
            }
        } catch (e) {}
    })()
    """
)

@OptIn(ExperimentalWasmJsInterop::class)
private fun jsRemoveStorage(key: String): Unit = js(
    """
    (() => {
        try {
            if (typeof window !== 'undefined' && window.localStorage) {
                window.localStorage.removeItem(key);
            }
        } catch (e) {}
    })()
    """
)

@OptIn(ExperimentalWasmJsInterop::class)
private fun jsPostBroadcast(channelName: String, message: String): Unit = js(
    """
    (() => {
        try {
            if (typeof BroadcastChannel !== 'undefined') {
                const ch = new BroadcastChannel(channelName);
                ch.postMessage(message);
                ch.close();
            }
        } catch (e) {}
    })()
    """
)

@OptIn(ExperimentalWasmJsInterop::class)
private fun jsSubscribeBroadcast(channelName: String, onMessage: (String) -> Unit): JsAny? = js(
    """
    (() => {
        try {
            if (typeof BroadcastChannel === 'undefined') return null;
            const ch = new BroadcastChannel(channelName);
            ch.onmessage = (event) => {
                if (typeof event.data === 'string') {
                    onMessage(event.data);
                }
            };
            return ch;
        } catch (e) {
            return null;
        }
    })()
    """
)

@OptIn(ExperimentalWasmJsInterop::class)
private fun jsCloseBroadcast(handle: JsAny): Unit = js(
    """
    (() => {
        try {
            if (handle && typeof handle.close === 'function') {
                handle.close();
            }
        } catch (e) {}
    })()
    """
)

@OptIn(ExperimentalWasmJsInterop::class)
private fun jsIsSpeechSupported(): Boolean = js(
    """
    (() => {
        try {
            return typeof window !== 'undefined' && 'speechSynthesis' in window && typeof SpeechSynthesisUtterance !== 'undefined';
        } catch (e) {
            return false;
        }
    })()
    """
)

@OptIn(ExperimentalWasmJsInterop::class)
private fun jsSpeakText(text: String, langTag: String, rate: Double): Unit = js(
    """
    (() => {
        try {
            if (typeof window === 'undefined' || !('speechSynthesis' in window) || typeof SpeechSynthesisUtterance === 'undefined') {
                return;
            }
            const synth = window.speechSynthesis;
            const pickVoice = (voices, targetLang) => {
                if (!voices || !voices.length) return null;
                const target = (targetLang || 'en-IN').toLowerCase();
                const prefix = target.split('-')[0];
                const score = (v) => {
                    const vLang = (v.lang || '').toLowerCase().replace('_', '-');
                    const vName = (v.name || '').toLowerCase();
                    let s = 0;
                    if (vLang === target) s += 100;
                    else if (vLang.startsWith(prefix + '-') || vLang === prefix) s += 60;
                    else return -1;
                    if (vName.includes('natural') || vName.includes('online')) s += 30;
                    if (vName.includes('google')) s += 20;
                    if (vName.includes('microsoft')) s += 15;
                    if (vLang.endsWith('-in')) s += 10;
                    if (!v.localService) s += 5;
                    return s;
                };
                let best = null;
                let bestScore = -1;
                for (let i = 0; i < voices.length; i++) {
                    const sc = score(voices[i]);
                    if (sc > bestScore) {
                        bestScore = sc;
                        best = voices[i];
                    }
                }
                return best;
            };

            const doSpeak = () => {
                synth.cancel();
                const utter = new SpeechSynthesisUtterance(text);
                utter.lang = langTag || 'en-IN';
                utter.rate = (rate && rate > 0.4 && rate < 2.0) ? rate : 0.94;
                utter.pitch = 1.0;
                utter.volume = 1.0;
                const voices = synth.getVoices ? synth.getVoices() : [];
                const chosen = pickVoice(voices, utter.lang);
                if (chosen) {
                    utter.voice = chosen;
                    utter.lang = chosen.lang || utter.lang;
                }
                synth.speak(utter);
            };

            const currentVoices = synth.getVoices ? synth.getVoices() : [];
            if ((!currentVoices || currentVoices.length === 0) && typeof synth.addEventListener === 'function') {
                let spoken = false;
                const onVoices = () => {
                    if (spoken) return;
                    spoken = true;
                    synth.removeEventListener('voiceschanged', onVoices);
                    doSpeak();
                };
                synth.addEventListener('voiceschanged', onVoices);
                setTimeout(() => {
                    if (!spoken) {
                        spoken = true;
                        synth.removeEventListener('voiceschanged', onVoices);
                        doSpeak();
                    }
                }, 180);
            } else {
                doSpeak();
            }
        } catch (e) {}
    })()
    """
)

@OptIn(ExperimentalWasmJsInterop::class)
private fun jsStopSpeech(): Unit = js(
    """
    (() => {
        try {
            if (typeof window !== 'undefined' && 'speechSynthesis' in window) {
                window.speechSynthesis.cancel();
            }
        } catch (e) {}
    })()
    """
)

@OptIn(ExperimentalWasmJsInterop::class)
private fun jsCurrentHash(): String = js(
    """
    (() => {
        try {
            if (typeof window !== 'undefined' && window.location) {
                return window.location.hash || '';
            }
        } catch (e) {}
        return '';
    })()
    """
)

@OptIn(ExperimentalWasmJsInterop::class)
private fun jsSetHash(hash: String): Unit = js(
    """
    (() => {
        try {
            if (typeof window !== 'undefined' && window.location) {
                if (window.location.hash !== hash) {
                    window.location.hash = hash;
                }
            }
        } catch (e) {}
    })()
    """
)

@OptIn(ExperimentalWasmJsInterop::class)
private fun jsSubscribeHashChange(onHash: (String) -> Unit): JsAny? = js(
    """
    (() => {
        try {
            if (typeof window === 'undefined') return null;
            const listener = () => {
                onHash(window.location.hash || '');
            };
            window.addEventListener('hashchange', listener);
            return listener;
        } catch (e) {
            return null;
        }
    })()
    """
)

@OptIn(ExperimentalWasmJsInterop::class)
private fun jsUnsubscribeHashChange(handle: JsAny): Unit = js(
    """
    (() => {
        try {
            if (typeof window !== 'undefined' && handle) {
                window.removeEventListener('hashchange', handle);
            }
        } catch (e) {}
    })()
    """
)

@OptIn(ExperimentalWasmJsInterop::class)
private fun jsOpenHashInNewTab(hash: String): Unit = js(
    """
    (() => {
        try {
            if (typeof window !== 'undefined') {
                const base = window.location.href.split('#')[0];
                window.open(base + hash, '_blank');
            }
        } catch (e) {}
    })()
    """
)

@OptIn(ExperimentalWasmJsInterop::class)
private fun jsIsFullscreenSupported(): Boolean = js(
    """
    (() => {
        try {
            return typeof document !== 'undefined' && Boolean(document.documentElement && document.documentElement.requestFullscreen);
        } catch (e) {
            return false;
        }
    })()
    """
)

@OptIn(ExperimentalWasmJsInterop::class)
private fun jsIsFullscreen(): Boolean = js(
    """
    (() => {
        try {
            return typeof document !== 'undefined' && Boolean(document.fullscreenElement);
        } catch (e) {
            return false;
        }
    })()
    """
)

@OptIn(ExperimentalWasmJsInterop::class)
private fun jsToggleFullscreen(): Unit = js(
    """
    (() => {
        try {
            if (typeof document === 'undefined') return;
            if (document.fullscreenElement) {
                document.exitFullscreen();
            } else if (document.documentElement && document.documentElement.requestFullscreen) {
                document.documentElement.requestFullscreen();
            }
        } catch (e) {}
    })()
    """
)

@OptIn(ExperimentalWasmJsInterop::class)
private fun jsSubscribeFullscreenChange(onChange: (Boolean) -> Unit): JsAny? = js(
    """
    (() => {
        try {
            if (typeof document === 'undefined') return null;
            const listener = () => {
                onChange(Boolean(document.fullscreenElement));
            };
            document.addEventListener('fullscreenchange', listener);
            return listener;
        } catch (e) {
            return null;
        }
    })()
    """
)

@OptIn(ExperimentalWasmJsInterop::class)
private fun jsUnsubscribeFullscreenChange(handle: JsAny): Unit = js(
    """
    (() => {
        try {
            if (typeof document !== 'undefined' && handle) {
                document.removeEventListener('fullscreenchange', handle);
            }
        } catch (e) {}
    })()
    """
)
