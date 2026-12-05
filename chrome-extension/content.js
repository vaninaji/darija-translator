let timer = null;
let lastSent = "";

function pushSelection() {
    const text = (window.getSelection()?.toString() || "").trim();
    if (!text || text.length > 2000 || text === lastSent) return;
    lastSent = text;
    try {
        chrome.runtime.sendMessage({ type: "selection", text });
    } catch (e) {
        // extension was reloaded; refresh the page to reconnect
    }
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