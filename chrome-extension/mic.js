navigator.mediaDevices.getUserMedia({ audio: true })
    .then(() => { document.body.textContent = "Microphone allowed. You can close this tab."; })
            .catch((e) => { document.body.textContent = "Denied: " + e.message; });
