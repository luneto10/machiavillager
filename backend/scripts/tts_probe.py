"""Speak one line with an Azure MAI voice in one style, and save it as a WAV file to listen to.

Put the Speech resource's key and region in the repo-root .env (never committed):
    MACHIAVILLAGER_AZURE_SPEECH_KEY=<key 1>
    MACHIAVILLAGER_AZURE_SPEECH_REGION=eastus
Then, from backend/:
    uv run python scripts/tts_probe.py --style whispering --out probe.wav

The voice and style are options, so one run per style gives a fair side-by-side. The line is
XML-escaped and the style is checked against a closed list, so no free text reaches the SSML.
"""

import argparse
import sys
import urllib.error
import urllib.request
from xml.sax.saxutils import escape

from machiavillager.infrastructure.settings import Settings

# The styles listed for the MAI-Voice Caio and Luana voices, plus "default" for no style.
STYLES = (
    "default", "angry", "confused", "determined", "disgusted", "embarrassed", "excited",
    "fearful", "happy", "hopeful", "jealous", "joyful", "regretful", "relieved", "sad",
    "shouting", "softvoice", "surprised", "whispering",
)  # fmt: skip

DEFAULT_TEXT = "Você achou que eu não ia perceber? Eu vejo tudo, luneto10."
DEFAULT_VOICE = "pt-BR-Caio:MAI-Voice-2.1-Flash"
OUTPUT_FORMAT = "riff-24khz-16bit-mono-pcm"
TIMEOUT_SECONDS = 30


def build_ssml(text: str, voice: str, style: str, locale: str) -> str:
    """The SSML for one line. A style of "default" leaves the express-as wrapper out."""

    body = escape(text)
    if style != "default":
        body = f'<mstts:express-as style="{style}">{body}</mstts:express-as>'
    return (
        "<speak version='1.0' xmlns='http://www.w3.org/2001/10/synthesis' "
        f"xmlns:mstts='http://www.w3.org/2001/mstts' xml:lang='{locale}'>"
        f"<voice name='{voice}'>{body}</voice></speak>"
    )


def synthesize(ssml: str, key: str, region: str) -> bytes:
    request = urllib.request.Request(
        f"https://{region}.tts.speech.microsoft.com/cognitiveservices/v1",
        data=ssml.encode("utf-8"),
        headers={
            "Ocp-Apim-Subscription-Key": key,
            "Content-Type": "application/ssml+xml",
            "X-Microsoft-OutputFormat": OUTPUT_FORMAT,
            "User-Agent": "machiavillager-tts-probe",
        },
    )
    with urllib.request.urlopen(request, timeout=TIMEOUT_SECONDS) as response:  # noqa: S310
        return response.read()


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument("--text", default=DEFAULT_TEXT)
    parser.add_argument("--voice", default=DEFAULT_VOICE)
    parser.add_argument("--style", default="default", choices=STYLES)
    parser.add_argument("--locale", default="pt-BR")
    parser.add_argument("--out", default="probe.wav")
    args = parser.parse_args()

    settings = Settings()
    if settings.azure_speech_key is None or not settings.azure_speech_region:
        print(
            "Set MACHIAVILLAGER_AZURE_SPEECH_KEY and MACHIAVILLAGER_AZURE_SPEECH_REGION "
            "in the repo-root .env.",
            file=sys.stderr,
        )
        return 2
    key = settings.azure_speech_key.get_secret_value()
    region = settings.azure_speech_region

    ssml = build_ssml(args.text, args.voice, args.style, args.locale)
    try:
        audio = synthesize(ssml, key, region)
    except urllib.error.HTTPError as error:
        # Status and reason tell a bad key from a bad voice; the key is never printed.
        print(f"Azure refused the request: HTTP {error.code} {error.reason}", file=sys.stderr)
        return 1

    with open(args.out, "wb") as handle:
        handle.write(audio)
    print(f"Wrote {len(audio)} bytes to {args.out} ({args.voice}, style {args.style}).")
    return 0


if __name__ == "__main__":
    sys.exit(main())
