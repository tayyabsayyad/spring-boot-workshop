# Session 00 — Environment Setup

> **Duration:** ~1 hour · **Type:** Setup (no coding yet)

## Objectives

By the end of this session, you will:
1. Install and verify the Java Development Kit (JDK 17+)
2. Install IntelliJ IDEA and understand its key panels
3. Install and configure Git, and create a GitHub account
4. Install Postman for testing APIs
5. Verify your entire toolchain with a "Hello World" sanity check

## Outcomes

You will have a fully working development environment, ready to build and run Spring Boot
applications, manage code with Git, and test REST APIs — before writing a single line of
application code.

---

## 1. Install JDK 17 (or later)

Spring Boot 3.x requires Java 17 or later.

**Windows / macOS / Linux:**
1. Download the JDK from [Adoptium (Eclipse Temurin)](https://adoptium.net/) — choose the
   **LTS** version (17 or 21).
2. Run the installer, accepting defaults.
3. Verify the install:

```bash
java -version
javac -version
```

You should see something like:
```
openjdk version "17.0.x" ...
```

> **Troubleshooting:** If `java -version` shows an older version (like Java 8), you likely
> have multiple JDKs installed. You'll set the correct one *inside* IntelliJ in Section 2,
> which is what actually matters for this workshop.

## 2. Install IntelliJ IDEA

1. Download **IntelliJ IDEA Community Edition** (free, and everything in this workshop works
   on it) from https://www.jetbrains.com/idea/download/
2. Install and launch it.
3. On first launch, skip importing settings unless you have a previous config.

### Get familiar with the IDE

Open any existing project (or click "New Project" and cancel to look around) and locate:

| Panel | Where | Purpose |
|---|---|---|
| **Project tool window** | Left edge (`Alt+1` / `Cmd+1`) | File/folder tree of your project |
| **Editor** | Center | Where you write code |
| **Run tool window** | Bottom (`Alt+4` / `Cmd+4`) | Console output when you run your app |
| **Maven tool window** | Right edge | Lists dependencies & lifecycle goals (`clean`, `install`, etc.) |
| **Git tool window** | Bottom (`Alt+9` / `Cmd+9`) | Commit history, changes, branches |

### Configure the Project SDK

1. `File → Project Structure` (`Cmd+;` on macOS, `Ctrl+Alt+Shift+S` on Windows)
2. Under **Project**, set **SDK** to your installed JDK 17. If it's not listed, click
   **Add SDK → Download JDK**, pick version 17, and let IntelliJ fetch it for you.

## 3. Install Git & Create a GitHub Account

1. Download Git from https://git-scm.com/downloads and install it.
2. Verify:
   ```bash
   git --version
   ```
3. Configure your identity (used on every commit):
   ```bash
   git config --global user.name "Your Name"
   git config --global user.email "you@example.com"
   ```
4. If you don't have one, create a free account at https://github.com — this is where you'll
   push your finished workshop project at the end (Session 08).
5. In IntelliJ, confirm Git is detected: `Settings/Preferences → Version Control → Git` →
   click **Test** next to the Git executable path. It should say "Git executable works fine."

## 4. Install Postman

We'll use Postman throughout the workshop to send HTTP requests to the APIs you build.

1. Download from https://www.postman.com/downloads/ and install.
2. Open it once, and you can skip creating an account (choose "Skip and go to the app" /
   use it in lightweight/guest mode) — a free account is fine too if you want request history
   saved to the cloud.

> **Alternative:** IntelliJ Ultimate has a built-in HTTP Client. If you're on Community
> Edition (most students), Postman is the way to go — that's what this workshop uses.

## 5. Sanity Check — Create a Throwaway Project

Let's confirm everything works together before Session 01, using a minimal non-Spring project.

1. In IntelliJ: `File → New → Project`
2. Choose **Java** on the left, name it `sanity-check`, confirm SDK is `17`, click **Create**.
3. In `src/Main.java` (IntelliJ creates this for simple projects, or right-click `src` →
   `New → Java Class` → name it `Main`), write:

```java
public class Main {
    public static void main(String[] args) {
        System.out.println("Environment is ready!");
    }
}
```

4. Click the green ▶ run arrow next to `main`, or press `Ctrl+Shift+F10` / `Ctrl+Shift+R`.
5. Confirm you see `Environment is ready!` in the **Run** panel at the bottom.

If that worked — JDK, IntelliJ, and the run/debug pipeline are all functioning correctly.
You can delete this `sanity-check` project; we won't need it again.

---

## Checklist before moving on

- [ ] `java -version` shows 17+
- [ ] IntelliJ opens and can run a simple Java program
- [ ] `git --version` works and `git config --global user.name/user.email` are set
- [ ] You have a GitHub account
- [ ] Postman is installed and opens

**Next:** [Session 01 — Spring & Spring Boot Fundamentals →](../session-01-spring-boot-fundamentals/README.md)
