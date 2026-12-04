import React, { useState } from "react";
import { Text, TextInput, Button, ActivityIndicator, StyleSheet, ScrollView } from "react-native";
import * as Speech from "expo-speech";
import { encode } from "base-64";

const API = "https://nonmodifying-nonirately-sherika.ngrok-free.dev/api/translate";
const AUTH = "Basic " + encode("admin:change-me"); // must match API_USER:API_PASS

export default function App() {
  const [text, setText] = useState("");
  const [out, setOut] = useState("");
  const [loading, setLoading] = useState(false);

  const translate = async () => {
    if (!text.trim()) return;
    setLoading(true);
    setOut("");
    try {
      const r = await fetch(API, {
        method: "POST",
        headers: {
          "Content-Type": "application/json",
          Authorization: AUTH,
          "ngrok-skip-browser-warning": "true",
        },
        body: JSON.stringify({ text }),
      });
      if (r.status === 401) throw new Error("Wrong credentials");
      if (!r.ok) throw new Error("Server error " + r.status);
      setOut((await r.json()).translation);
    } catch (e) {
      setOut("Error: " + e.message);
    } finally {
      setLoading(false);
    }
  };

  const speak = () => Speech.speak(out, { language: "ar" });

  return (
      <ScrollView contentContainerStyle={s.c}>
        <Text style={s.h}>English to Darija</Text>
        <TextInput
            style={s.in}
            multiline
            placeholder="Type English text..."
            value={text}
            onChangeText={setText}
        />
        <Button title="Translate" onPress={translate} />
        {loading && <ActivityIndicator style={{ marginTop: 16 }} />}
        {!!out && (
            <>
              <Text style={s.out}>{out}</Text>
              <Button title="Read aloud" onPress={speak} />
            </>
        )}
      </ScrollView>
  );
}

const s = StyleSheet.create({
  c: { padding: 24, paddingTop: 60 },
  h: { fontSize: 24, fontWeight: "bold", marginBottom: 16 },
  in: { borderWidth: 1, borderColor: "#aaa", borderRadius: 8, padding: 10, minHeight: 100, marginBottom: 12 },
  out: { fontSize: 22, textAlign: "right", writingDirection: "rtl", marginVertical: 16 },
});