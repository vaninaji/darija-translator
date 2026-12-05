const MENU_ID = "translate-darija";

chrome.runtime.onInstalled.addListener(() => {
    chrome.contextMenus.create({
        id: MENU_ID,
        title: "Translate to Darija",
        contexts: ["selection"]
    });
    chrome.sidePanel.setPanelBehavior({ openPanelOnActionClick: true }); // toolbar icon opens the panel too
});

chrome.contextMenus.onClicked.addListener((info, tab) => {
    if (info.menuItemId !== MENU_ID || !tab) return;
    chrome.sidePanel.open({ tabId: tab.id }); // FIRST and synchronous: any await before it loses the user gesture
    chrome.storage.session.set({
        pending: { text: info.selectionText, ts: Date.now() }
    });
});

chrome.runtime.onMessage.addListener((msg) => {
    if (msg && msg.type === "selection" && msg.text) {
        chrome.storage.session.set({
            pending: { text: msg.text, ts: Date.now(), autoTranslate: false }
        });
    }
});