# Ethics & Scope

`javelin` is an **educational Remote Access Tool**. It exists to teach how
RATs work, what their network/host signals look like, and how the JVM offers
ample primitives for both offense and defense.

## Authorized use

- On systems you own
- On lab/VM environments under your control
- In CTF or research contexts where you have explicit permission
- For demos in talks, classes, or interview prep

## Hard limits — what this project will not become

- No anti-AV / anti-EDR evasion designed for production deployment
- No automated propagation (worm, lateral movement)
- No kernel-level persistence (no rootkit, no driver, no LD_PRELOAD bypass)
- No real credential harvesting (any keylogger demo is opt-in and banner-loud)
- No exfiltration of anything outside the controlled lab environment

## Built-in friction

The agent refuses to start unless one of the following is true:

1. The environment variable `JAVELIN_LAB_ACK=1` is set, or
2. The agent is running inside the `javelin-lab` Docker network

This is deliberate. Removing it is a single edit but takes a conscious choice,
and that choice is the line between "I am running this in my lab" and "I am
abusing this software". The friction makes accidental misuse harder.

The agent always prints a startup banner identifying itself as `javelin-lab`
and uses an obvious package namespace (`lab.javelin.agent.*`).

## If you find this code in the wild

Please report it. The intent of every artifact in this repo is teaching, not
deployment. If someone has stripped the guardrails to use it on a real target,
they have done so deliberately and against the project's stated terms.
