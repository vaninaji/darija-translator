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
    <title>Darija Translator (PHP)</title>
</head>
<body style="font-family:sans-serif;max-width:600px;margin:30px auto">
<h2>English to Darija</h2>
<form method="post">
    <textarea name="text" rows="4" style="width:100%"><?= htmlspecialchars($text) ?></textarea><br>
    <button type="submit">Translate</button>
</form>
<?php if ($error): ?>
    <p style="color:red"><?= htmlspecialchars($error) ?></p>
<?php endif; ?>
<?php if ($result): ?>
    <p dir="rtl" style="font-size:22px;border:1px solid #ccc;padding:10px"><?= htmlspecialchars($result) ?></p>
<?php endif; ?>
</body>
</html>