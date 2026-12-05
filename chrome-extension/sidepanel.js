const $ = (id) => document.getElementById(id);
const DEFAULTS = {
    url: "http://localhost:8080/api/translate",
    user: "admin",
    pass: "secret"
};
let lastTs = 0;

const getCfg = async () => ({
    ...DEFAULTS,
    ...(await chrome.storage.local.get(["url", "user", "pass"]))
});

async function translate(text) {
    text = (text || "").trim();
    if (!text) return;
    $("out").textContent = "Translating...";
    try {
        const c = await getCfg();
        const res = await fetch(c.url, {
            method: "POST",
            headers: {
                "Content-Type": "application/json",
                "Authorization": "Basic " + btoa(c.user + ":" + c.pass)
            },
            body: JSON.stringify({ text })
        });
        if (res.status === 401) throw new Error("Wrong username/password (see Settings)");
        if (!res.ok) {
            const j = await res.json().catch(() => ({}));
            throw new Error(j.error || "Server error " + res.status);
        }
        $("out").textContent = (await res.json()).translation;
    } catch (e) {
        $("out").textContent = "Error: " + e.message;
    }
}

// Takes a pending selection once: ignores old ones (stale) and ones already handled (dedupe).
function handlePending(p) {
    if (!p || !p.text || p.ts <= lastTs || Date.now() - p.ts > 15000) return;
    lastTs = p.ts;
    $("src").value = p.text;
    if (p.autoTranslate !== false) {
        translate(p.text);
    }
}

chrome.storage.onChanged.addListener((ch, area) => {
    if (area === "session" && ch.pending) handlePending(ch.pending.newValue);
});

chrome.storage.session.get("pending").then(({ pending }) => handlePending(pending));

$("go").onclick = () => translate($("src").value);
$("copy").onclick = () => navigator.clipboard.writeText($("out").textContent);

// Voice handling with fallback array initialization
let cachedVoices = [];
function updateVoices() {
    cachedVoices = speechSynthesis.getVoices();
}
if (typeof speechSynthesis !== "undefined") {
    speechSynthesis.onvoiceschanged = updateVoices;
    updateVoices();
}

function arabicVoice() {
    const v = cachedVoices.length ? cachedVoices : speechSynthesis.getVoices();
    return v.find((x) => x.lang === "ar-MA") || v.find((x) => x.lang.startsWith("ar")) || null;
}

$("speak").onclick = () => {
    const text = $("out").textContent;
    if (!text) return;
    const u = new SpeechSynthesisUtterance(text);
    const v = arabicVoice();
    if (v) {
        u.voice = v;
        u.lang = v.lang;
    } else {
        u.lang = "ar-SA";
    }
    speechSynthesis.cancel();
    speechSynthesis.speak(u);
};

// Voice-to-voice: English speech -> translate -> read aloud
$("mic").onclick = () => {
    const SR = window.SpeechRecognition || window.webkitSpeechRecognition;
    if (!SR) {
        $("out").textContent = "Speech recognition not supported";
        return;
    }
    const rec = new SR();
    rec.lang = "en-US";
    rec.onresult = async (e) => {
        const t = e.results[0][0].transcript;
        $("src").value = t;
        await translate(t);
        $("speak").click();
    };
    rec.onerror = (e) => {
        $("out").textContent = "Mic error: " + e.error;
        if (e.error === "not-allowed") {
            chrome.tabs.create({ url: chrome.runtime.getURL("mic.html") });
        }
    };
    rec.start();
};

// Settings initialization and save handler
getCfg().then((c) => {
    $("url").value = c.url;
    $("user").value = c.user;
    $("pass").value = c.pass;
});

$("save").onclick = () => {
    chrome.storage.local.set({
        url: $("url").value,
        user: $("user").value,
        pass: $("pass").value
    });
};