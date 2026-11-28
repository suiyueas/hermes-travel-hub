/**
 * 语音能力封装（Web Speech API）
 * - 语音朗读： SpeechSynthesisUtterance
 * - 语音输入： SpeechRecognition / webkitSpeechRecognition
 * 不支持时返回明确状态，调用方给出提示，不抛异常。
 */
export const speechSynthesisSupported = typeof window !== 'undefined' && 'speechSynthesis' in window
export const speechRecognitionSupported = typeof window !== 'undefined' &&
  !!(window.SpeechRecognition || window.webkitSpeechRecognition)

let currentUtterance = null

/** 朗读文本；重复调用会替换当前朗读 */
export function speak(text, options = {}) {
  if (!speechSynthesisSupported || !text) return false
  try {
    window.speechSynthesis.cancel()
    const utterance = new SpeechSynthesisUtterance(String(text).replace(/<[^>]+>/g, ''))
    utterance.lang = options.lang || 'zh-CN'
    utterance.rate = options.rate || 1
    utterance.pitch = options.pitch || 1
    currentUtterance = utterance
    window.speechSynthesis.speak(utterance)
    return true
  } catch {
    return false
  }
}

export function stopSpeaking() {
  if (!speechSynthesisSupported) return
  try { window.speechSynthesis.cancel() } catch { /* ignore */ }
  currentUtterance = null
}

export function isSpeaking() {
  return speechSynthesisSupported && window.speechSynthesis.speaking
}

/**
 * 开始语音输入。
 * @param {(text: string) => void} onResult 识别到文本时回调
 * @param {() => void} onEnd 识别结束时回调
 * @returns {Object|null} recognition 实例（可用于 stop）
 */
export function startListening(onResult, onEnd) {
  if (!speechRecognitionSupported) return null
  try {
    const Recognition = window.SpeechRecognition || window.webkitSpeechRecognition
    const recognition = new Recognition()
    recognition.lang = 'zh-CN'
    recognition.interimResults = false
    recognition.maxAlternatives = 1
    recognition.onresult = (event) => {
      const text = event.results?.[0]?.[0]?.transcript
      if (text) onResult(text)
    }
    recognition.onend = () => onEnd?.()
    recognition.onerror = () => onEnd?.()
    recognition.start()
    return recognition
  } catch {
    return null
  }
}

export function stopListening(recognition) {
  try { recognition?.stop() } catch { /* ignore */ }
}
