#!/usr/bin/env python3
import argparse
import sys
import requests


def translate(text, url, user, pwd):
    r = requests.post(url, json={"text": text}, auth=(user, pwd), timeout=70)
    if r.status_code == 401:
        sys.exit("Wrong username or password")
    if not r.ok:
        try:
            msg = r.json().get("error", r.text)
        except ValueError:
            msg = r.text
        sys.exit(f"Server error {r.status_code}: {msg}")
    return r.json()["translation"]


def main():
    sys.stdout.reconfigure(encoding="utf-8")
    ap = argparse.ArgumentParser(description="Darija translator client")
    ap.add_argument("text", nargs="*", help="text to translate (omit for interactive mode)")
    ap.add_argument("--url", default="http://localhost:8080/api/translate")
    ap.add_argument("-u", "--user", default="admin")
    ap.add_argument("-p", "--password", default="change-me")
    a = ap.parse_args()

    if a.text:
        print(translate(" ".join(a.text), a.url, a.user, a.password))
        return

    print("Type English text (Ctrl+C to quit)")
    while True:
        try:
            t = input("EN> ").strip()
        except (EOFError, KeyboardInterrupt):
            break
        if t:
            print("AR>", translate(t, a.url, a.user, a.password))


if __name__ == "__main__":
    main()