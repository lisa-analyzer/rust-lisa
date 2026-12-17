![Rust](https://img.shields.io/badge/rust-%23000000.svg?style=style-flat-black&logo=rust&logoColor=white)
![Java](https://img.shields.io/badge/java-%23ED8B00.svg?style=style-flat&logo=java&logoColor=white)
![Gradle](https://img.shields.io/badge/Gradle-02303A.svg?style=style-flat&logo=Gradle&logoColor=white)
![GitHub Workflow Status (branch)](https://img.shields.io/github/actions/workflow/status/lisa-analyzer/rust-lisa/gradle-master.yml?branch=master)
![GitHub last commit](https://img.shields.io/github/last-commit/lisa-analyzer/rust-lisa)

# RustLiSA
An abstract interpretation-based static analyzer for [Rust](https://www.rust-lang.org/) built upon [LiSA](https://unive-ssv.github.io/lisa/) (Library for Static Analysis)

# 🛠 Build
RustLiSA is a [Gradle](https://gradle.org/) project (the Gradle wrapper is included) built upon [LiSA](https://github.com/lisa-analyzer/lisa) 1.0, and it requires [Java 21](https://adoptium.net/temurin/releases/?version=21):
the build uses a Java 21 toolchain, that Gradle downloads if it is not installed, but Gradle itself must run on Java 17 or newer.

```bash
cd rust-lisa
./gradlew build
```

All the dependencies, LiSA included, are published on Maven Central: no credentials are needed.
To use LiSA versions published only on [GitHub Packages](https://github.com/lisa-analyzer/lisa/packages) (e.g., snapshots), run `cp ./rust-lisa/.env.example ./rust-lisa/.env` and fill in your GitHub username and a token with the `read:packages` scope (`.env` is ignored by git).

To develop in [IntelliJ IDEA](https://www.jetbrains.com/idea/), open the `rust-lisa` folder as a Gradle project, using a Java 21 SDK for both the project and Gradle (*Settings* > *Build, Execution, Deployment* > *Build Tools* > *Gradle* > *Gradle JVM*).

# ⚙️ Run
Run RustLiSA passing the path to a Rust file as first argument, either from IntelliJ IDEA (run `it.unipr.RustLiSA`) or with
```bash
cd rust-lisa
./gradlew run --args="/path/to/file.rs"
```

The results will be put under the `output` folder, with the analysis report, the analysis results in JSON and an HTML view of the [LiSA](https://github.com/lisa-analyzer/lisa) CFGs.

You can run other gradle task with
```bash
./rust-lisa/gradlew -q :tasks --all
```

# 🎯 Contribute
Before every commit it is necessary to open a new branch with
```bash
git checkout -b <branch-name>
```
then you can start committing on that branch.
Once you have finished, you first need to run
```bash
./rust-lisa/gradlew build
./rust-lisa/gradlew spotlessApply
```
and commit every change made to the files.

After that, you can open a Pull Request, marking the reviewers and adding tags about the PR, also with a short description.

# :rocket: Next steps
 - complete compilation from Rust constructs to LiSA control-flow graph nodes
 - complete `semantics` methods of Rust control-flow graph nodes
 - integrate [APRON](https://github.com/antoinemine/apron) for numerical analyses

