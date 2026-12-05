let timer = null;
let lastSent = "";

function pushSelection() {
    const text = (window.getSelection()?.toString() || "").trim();
    if (!text || text.length > 2000 || text === lastSent) return;
    lastSent = text;
    chrome.storage.session.set({
        pending: { text, ts: Date.now(), autoTranslate: false }
    });
}

document.addEventListener("mouseup", () => {
    clearTimeout(timer);
    timer = setTimeout(pushSelection, 250);
});

document.addEventListener("keyup", (e) => {
    if (e.key === "Shift" || e.key.startsWith("Arrow")) {
        clearTimeout(timer);
        timer = setTimeout(pushSelection, 250);
    }
});