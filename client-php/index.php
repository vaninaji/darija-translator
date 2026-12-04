<?php
$api = "http://localhost:8080/api/translate";
$user = "admin";
$pass = "change-me";
$text = trim($_POST["text"] ?? "");
$result = "";
$error = "";

if ($text !== "") {
    $ch = curl_init($api);
    curl_setopt_array($ch, [
            CURLOPT_RETURNTRANSFER => true,
            CURLOPT_POST => true,
            CURLOPT_HTTPHEADER => ["Content-Type: application/json"],
            CURLOPT_USERPWD => "$user:$pass", // Basic auth
            CURLOPT_POSTFIELDS => json_encode(["text" => $text], JSON_UNESCAPED_UNICODE),
            CURLOPT_TIMEOUT => 70,
    ]);
    $body = curl_exec($ch);
    $code = curl_getinfo($ch, CURLINFO_HTTP_CODE);
    if ($body === false) {
        $error = "Connection error: " . curl_error($ch);
    } elseif ($code === 401) {
        $error = "Wrong credentials";
    } elseif ($code !== 200) {
        $error = "Server error $code: " . (json_decode($body, true)["error"] ?? "");
    } else {
        $result = json_decode($body, true)["translation"] ?? "";
    }
}
?>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Darija Translator (PHP)</title>
    <style>
        :root {
            --bg: #f8fafc;
            --card-bg: #ffffff;
            --text-main: #0f172a;
            --text-muted: #64748b;
            --primary: #2563eb;
            --primary-hover: #1d4ed8;
            --error-bg: #fef2f2;
            --error-border: #fecaca;
            --error-text: #b91c1c;
            --border: #e2e8f0;
            --radius-md: 8px;
            --radius-lg: 12px;
            --shadow: 0 1px 3px 0 rgba(15, 23, 42, 0.08), 0 1px 2px -1px rgba(15, 23, 42, 0.06);
        }

        * {
            box-sizing: border-box;
            margin: 0;
            padding: 0;
        }

        body {
            font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, Oxygen, Ubuntu, Cantarell, sans-serif;
            background-color: var(--bg);
            color: var(--text-main);
            max-width: 640px;
            margin: 36px auto;
            padding: 0 16px;
            display: flex;
            flex-direction: column;
            gap: 16px;
        }

        .header {
            display: flex;
            align-items: center;
            justify-content: space-between;
        }

        h2 {
            font-size: 20px;
            font-weight: 600;
            color: var(--text-main);
        }

        .badge {
            font-size: 12px;
            font-weight: 500;
            background: #eff6ff;
            color: var(--primary);
            padding: 4px 10px;
            border-radius: 999px;
        }

        .card {
            background: var(--card-bg);
            border: 1px solid var(--border);
            border-radius: var(--radius-lg);
            padding: 16px;
            box-shadow: var(--shadow);
            display: flex;
            flex-direction: column;
            gap: 12px;
        }

        textarea {
            width: 100%;
            min-height: 110px;
            border: 1px solid var(--border);
            border-radius: var(--radius-md);
            padding: 12px;
            resize: vertical;
            font-family: inherit;
            font-size: 15px;
            line-height: 1.5;
            color: var(--text-main);
            background: #ffffff;
            outline: none;
            transition: border-color 0.15s ease, box-shadow 0.15s ease;
        }

        textarea:focus {
            border-color: var(--primary);
            box-shadow: 0 0 0 3px rgba(37, 99, 235, 0.12);
        }

        textarea::placeholder {
            color: var(--text-muted);
        }

        .actions {
            display: flex;
            align-items: center;
            justify-content: space-between;
            gap: 10px;
        }

        .btn {
            display: inline-flex;
            align-items: center;
            justify-content: center;
            gap: 6px;
            padding: 10px 18px;
            font-size: 14px;
            font-weight: 500;
            border-radius: var(--radius-md);
            border: 1px solid var(--border);
            background: #ffffff;
            color: var(--text-main);
            cursor: pointer;
            transition: all 0.15s ease;
        }

        .btn:hover {
            background: #f8fafc;
            border-color: #cbd5e1;
        }

        .btn-primary {
            background: var(--primary);
            color: #ffffff;
            border-color: var(--primary);
        }

        .btn-primary:hover {
            background: var(--primary-hover);
            border-color: var(--primary-hover);
        }

        .alert-error {
            background: var(--error-bg);
            border: 1px solid var(--error-border);
            color: var(--error-text);
            padding: 12px 14px;
            border-radius: var(--radius-md);
            font-size: 14px;
        }

        .result-card {
            background: var(--card-bg);
            border: 1px solid var(--border);
            border-radius: var(--radius-lg);
            padding: 16px;
            box-shadow: var(--shadow);
            display: flex;
            flex-direction: column;
            gap: 12px;
        }

        .result-label {
            font-size: 12px;
            font-weight: 600;
            text-transform: uppercase;
            letter-spacing: 0.04em;
            color: var(--text-muted);
        }

        .result-text {
            direction: rtl;
            text-align: right;
            font-size: 22px;
            line-height: 1.6;
            color: var(--text-main);
            padding: 12px 14px;
            background: #f8fafc;
            border: 1px solid var(--border);
            border-radius: var(--radius-md);
            word-break: break-word;
            white-space: pre-wrap;
        }

        .result-actions {
            display: flex;
            justify-content: flex-end;
        }
    </style>
</head>
<body>
<div class="header">
    <h2>English to Darija</h2>
    <span class="badge">EN ➔ AR</span>
</div>

<div class="card">
    <form method="post" style="display: flex; flex-direction: column; gap: 12px;">
        <textarea name="text" rows="4" placeholder="Type or paste English text here..."><?= htmlspecialchars($text) ?></textarea>
        <div class="actions">
            <button type="submit" class="btn btn-primary">Translate</button>
        </div>
    </form>
</div>

<?php if ($error): ?>
    <div class="alert-error"><?= htmlspecialchars($error) ?></div>
<?php endif; ?>

<?php if ($result !== ""): ?>
    <div class="result-card">
        <span class="result-label">Darija Translation</span>
        <div id="darija-out" dir="rtl" class="result-text"><?= htmlspecialchars($result) ?></div>
        <div class="result-actions">
            <button type="button" id="copy-btn" class="btn" onclick="copyTranslation()">📋 Copy</button>
        </div>
    </div>
<?php endif; ?>

<script>
    function copyTranslation() {
        const el = document.getElementById("darija-out");
        const btn = document.getElementById("copy-btn");
        if (!el) return;
        navigator.clipboard.writeText(el.innerText).then(() => {
            const prev = btn.textContent;
            btn.textContent = "✓ Copied";
            setTimeout(() => { btn.textContent = prev; }, 1500);
        });
    }
</script>
</body>
</html>