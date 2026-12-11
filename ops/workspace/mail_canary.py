"""Use the exact release, an isolated file database, and real SMTP to check two emails."""
from contextlib import contextmanager
from datetime import datetime, timedelta, timezone
from http.cookiejar import CookieJar
from pathlib import Path
from tempfile import TemporaryDirectory
from urllib.error import HTTPError, URLError
from urllib.request import HTTPSHandler, HTTPCookieProcessor, Request, build_opener
from uuid import uuid4
import json
import os
import shlex
import socket
import smtplib
import ssl
import subprocess
import sys
import time

RECIPIENT = "shinhyeok22@gmail.com"


def confirm_relay_login():
    context = ssl.create_default_context()
    last_failure = None
    for port in (587, 465):
        try:
            if port == 587:
                relay = smtplib.SMTP("smtp.gmail.com", port, timeout=12)
            else:
                relay = smtplib.SMTP_SSL("smtp.gmail.com", port, timeout=12, context=context)
            with relay:
                if port == 587:
                    relay.starttls(context=context)
                relay.login(RECIPIENT, os.environ["SPRING_MAIL_PASSWORD"])
        except smtplib.SMTPAuthenticationError as error:
            raise SystemExit(f"Gmail rejected the configured application credential (SMTP {error.smtp_code}).") from None
        except smtplib.SMTPResponseException as error:
            last_failure = f"SMTP {error.smtp_code}"
        except OSError as error:
            last_failure = type(error).__name__
        else:
            print(f"Authenticated Gmail SMTP connection established on {port}.", flush=True)
            return port
    raise SystemExit(f"Gmail SMTP preflight could not connect on either port ({last_failure}).")


@contextmanager
def serve(jar, root, tls, smtp_port, team=None):
    with socket.socket() as reserve:
        reserve.bind(("127.0.0.1", 0))
        port = reserve.getsockname()[1]
    origin = f"https://127.0.0.1:{port}/workspace"
    env = os.environ.copy()
    env["SPRING_MAIL_HOST"] = "smtp.gmail.com"
    env["SPRING_MAIL_PORT"] = str(smtp_port)
    env["SPRING_MAIL_USERNAME"] = RECIPIENT
    if team:
        env.update(DESK_AUTH_EMAIL_FROM=RECIPIENT, DESK_MAIL_FROM=RECIPIENT, DESK_MAIL_TEAMS=team)
    else:
        for key in ("DESK_AUTH_EMAIL_FROM", "DESK_MAIL_FROM", "DESK_MAIL_TEAMS"):
            env.pop(key, None)
    args = shlex.split(os.environ.get("DESK_CANARY_JAVA", "java")) + [ "-Xmx256m", "-jar", str(jar), "--spring.profiles.active=beta",
        "--server.address=127.0.0.1", f"--server.port={port}",
        "--server.servlet.context-path=/workspace", "--server.ssl.enabled=true",
        f"--server.ssl.key-store={root / 'https.p12'}", "--server.ssl.key-store-type=PKCS12",
        "--server.ssl.key-store-password=local-canary",
        f"--spring.datasource.url=jdbc:h2:file:{root / 'fixture'};MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;WRITE_DELAY=0",
        "--spring.mail.properties[mail.smtp.auth]=true",
    ]
    if smtp_port == 465:
        args.append("--spring.mail.properties[mail.smtp.ssl.enable]=true")
    else:
        args.extend(("--spring.mail.properties[mail.smtp.starttls.enable]=true",
                     "--spring.mail.properties[mail.smtp.starttls.required]=true"))
    with (root / "server.log").open("wb") as log:
        process = subprocess.Popen(args, env=env, stdout=log, stderr=subprocess.STDOUT)
        client = build_opener(HTTPSHandler(context=tls), HTTPCookieProcessor(CookieJar()))

        def call(route, data=None, expected=200):
            request = Request(origin + "/api/" + route,
                              data=None if data is None else json.dumps(data).encode(),
                              headers={"Content-Type": "application/json", "X-Desk-Request": "field-desk"})
            try:
                with client.open(request, timeout=30) as response:
                    assert response.status == expected, f"{route}: HTTP {response.status}"
                    return json.load(response)
            except HTTPError as error:
                if error.code != expected:
                    raise RuntimeError(f"{route}: HTTP {error.code}") from None
                return None

        try:
            for _ in range(90):
                if process.poll() is not None:
                    raise RuntimeError("The isolated workspace exited during startup.")
                try:
                    call("auth/methods")
                    break
                except URLError:
                    time.sleep(0.5)
            else:
                raise RuntimeError("The isolated workspace did not start.")
            yield call
        finally:
            process.terminate()
            try:
                process.wait(timeout=10)
            except subprocess.TimeoutExpired:
                process.kill()
                process.wait()


def main():
    if not os.environ.get("SPRING_MAIL_PASSWORD"):
        raise SystemExit("The existing SMTP secret is unavailable.")
    smtp_port = confirm_relay_login()
    jar = Path(sys.argv[1]).resolve(strict=True)
    with TemporaryDirectory(prefix="backflow-real-mail-") as directory:
        root = Path(directory)
        cert = root / "https.pem"
        key = root / "https.key"
        subprocess.run(
            ["openssl", "req", "-x509", "-newkey", "rsa:2048", "-nodes", "-days", "1",
             "-subj", "/CN=127.0.0.1", "-addext", "subjectAltName=IP:127.0.0.1",
             "-out", str(cert), "-keyout", str(key)],
            check=True, capture_output=True)
        subprocess.run(
            ["openssl", "pkcs12", "-export", "-out", str(root / "https.p12"),
             "-inkey", str(key), "-in", str(cert), "-passout", "pass:local-canary"],
            check=True, capture_output=True)
        tls = ssl.create_default_context(cafile=str(cert))
        run_id = os.environ.get("GITHUB_RUN_ID", "local")
        marker = "BackflowPath QA " + run_id
        credential = {"email": f"release-{uuid4().hex}@example.invalid", "password": uuid4().hex}
        with serve(jar, root, tls, smtp_port) as call:
            team = call("register", {**credential, "name": "Release verification", "company": marker})["user"]["team"]
            call("import", {"commit": True, "csv":
                "customer,site,address,utility,serial,type,location,email\n"
                f"Release check,Test site,10 Example Way,Portland Water Bureau,MAIL-QA,DC,Test location,{RECIPIENT}"})
            site = call("workspace")["sites"][0]
            expected = {field: site[field] for field in ("customer", "name", "address", "utility", "email")}
            date = datetime.now(timezone(timedelta(hours=-8))).date().isoformat()
            invoice = call("invoices/standalone", {"requestId": str(uuid4()), "siteId": site["id"],
                "expected": expected, "issued": date, "due": date,
                "fees": [{"description": "Synthetic verification invoice. Nothing owed.", "quantity": 1, "unitPrice": "0.01"}]})
        with serve(jar, root, tls, smtp_port, team) as call:
            assert call("auth/methods")["emailCode"] is True
            call("auth/email/send", {"email": RECIPIENT})
            print("Signup code accepted by the authenticated SMTP relay.", flush=True)
            call("login", credential)
            route = "invoices/" + invoice["id"]
            details = call(route + "/email-composer")
            assert details["email"] == RECIPIENT and details["sendEnabled"]
            send = {"requestId": str(uuid4()), "recipient": RECIPIENT, "expectedEmail": RECIPIENT, "includeReports": False}
            status = call(route + "/email-send", send)
            assert status["state"] == "Accepted", "Invoice mail did not reach relay acceptance."
            call(route + "/email-send", {**send, "requestId": str(uuid4())}, 409)
            assert call(route + "/email-composer")["attempts"][0]["state"] == "Accepted"
            print(f"Invoice accepted, recorded once, and duplicate blocked. Marker: {marker}", flush=True)


if __name__ == "__main__":
    main()
