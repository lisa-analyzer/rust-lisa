![Rust](https://img.shields.io/badge/rust-%23000000.svg?style=style-flat-black&logo=rust&logoColor=white)
![Java](https://img.shields.io/badge/java-%23ED8B00.svg?style=style-flat&logo=java&logoColor=white)
![Gradle](https://img.shields.io/badge/Gradle-02303A.svg?style=style-flat&logo=Gradle&logoColor=white)
![GitHub Workflow Status (branch)](https://img.shields.io/github/actions/workflow/status/lisa-analyzer/rust-lisa/gradle-master.yml?branch=master)
![GitHub last commit](https://img.shields.io/github/last-commit/lisa-analyzer/rust-lisa)

# RustLiSA
An abstract interpretation-based static analyzer for [Rust](https://www.rust-lang.org/) built upon [LiSA](https://github.com/lisa-analyzer/lisa) (Library for Static Analysis).
RustLiSA parses Rust source files, translates them into LiSA control-flow graphs and analyzes them with LiSA.

# 🛠 Build
RustLiSA is a [Gradle](https://gradle.org/) project (the Gradle wrapper is included) built upon LiSA 1.0, and it requires [Java 21](https://adoptium.net/temurin/releases/?version=21).
The build uses a Java 21 toolchain, that Gradle downloads if it is not installed, but Gradle itself must run on Java 17 or newer:
if the build fails with *Dependency requires at least JVM runtime version 17*, point `JAVA_HOME` to Java 21 (e.g., `export JAVA_HOME=$(/usr/libexec/java_home -v 21)` on macOS).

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
Relative paths are resolved from the `rust-lisa` folder.
A file with syntax errors (e.g., syntax that is not supported) is not analyzed: RustLiSA stops with all the errors and their locations.
The file is the crate root: its modules, declared inline (`mod m { .. }`) or in their own files (`mod m;`, that is `m.rs` or `m/mod.rs` next to it), are analyzed with it. A module is a LiSA `CodeUnit` named after its path (e.g., `geometry::shapes`), and so are its structs, enums and traits (e.g., `geometry::Point`); names are resolved through `use` declarations (also with nested groups, e.g., `use geometry::{area, shapes::{self, side}};`), `self`, `super` and `crate`, also the variants of the enums of the crate (e.g., `Red` and `Circle(r)`, as values and as patterns, after `use Color::*;` or `use Shape::Circle;`).

RustLiSA runs an analysis with a field-sensitive point-based heap (one abstract location for each allocation site, with one value for each field), intervals and inferred types, with the RTA call graph and a fully context-sensitive interprocedural analysis (`RustEntryStateContextBasedAnalysis`).
A recursive call is analyzed as a normal call while the values of its parameters are new (e.g., `fact(4)` is analyzed as `fact(3)`, `fact(2)` and `fact(1)`), up to 200 calls of the same function on the call stack and 1000 calls of each function, and the recursion is then solved with a fixpoint (e.g., `fact(n)` with an unknown `n`).
Calls to code that is not in the program (e.g., `println!`, functions declared in `extern` blocks, or functions outside the crate, such as `std::cmp::max(a, b)`, `max(a, b)` after `use std::cmp::max;` or `use std::cmp::*;`, `drop(x)` of the prelude, or `i32::abs(x)`) and calls of values (e.g., `f(x)` in `fn apply<F: Fn(i32) -> i32>(f: F, x: i32)`, or through a function pointer) return an unknown value of their declared type (LiSA's `ReturnTopPolicy`), even if a module of the crate declares a function with the same name, and the constants outside the crate (e.g., `i32::MAX`) are unknown values.
A method call whose receiver might be of a type with no such method in the program (e.g., `v.len()`, with `v` a `Vec` or an unknown value) is both a call to the methods of the program it is resolved to (e.g., the `len` of a struct of the crate) and a call to code that is not in the program, and its result is the lub of both.
The types outside the crate (e.g., `Vec<i32>`, `String`, `std::collections::HashMap<K, V>` or `Option<T>`), the type parameters (e.g., `T` in `fn id<T>(x: T) -> T`), the types implementing a trait (e.g., `impl Shape` in `fn area(s: impl Shape)` or `fn square() -> impl Shape`) and the function pointer types (e.g., `fn(i32) -> i32`) stand for any type (LiSA's `Untyped`), and so their values are unknown (closures, e.g., `|k| k + 1`, are not supported); a trait object (e.g., `&dyn Shape`, `&(dyn Shape + Send)` or `&Shape` in Rust 2015) is of the type of its trait of the crate, standing for any type implementing it, or of any type if its trait is outside the crate (e.g., `dyn Fn(i32) -> i32` or `dyn std::error::Error`); a struct or an enum can implement a trait outside the crate (e.g., `impl fmt::Display for Point` or `impl Clone for Point`), whose methods are then methods of the type.
Constants and statics initialized by a literal (e.g., `const MAX: i32 = 10;`) are read as their values, the other ones are set before `main` runs, by an initializer (`RUSTLISA_STATICS`) of each module, type and trait, each one after the constants and the statics it reads (e.g., `const C: i32 = D * 2;` after `const D: i32 = E + 1;`), as Rust evaluates them regardless of the order of their declarations.
The last arm of a `match` is taken when the other ones are not, as a `match` is exhaustive in a program that compiles (e.g., `B` in `match c { A => 1, B => 2 }`, also when `c` might be `A` or `B`).
The `?` operator either yields an unknown value or returns the residual (`None` or `Err(e)`) from the function, through LiSA's error states and catch blocks; the values of `Option` and `Result` are not modeled yet.
Local variables whose address is taken (e.g., `&x` or `&mut x as *mut i32`) are stored in memory cells (`pp@<function>::x`), so that the heap analysis tracks the references to them. Tuples, structs and arrays are values, copied when assigned, also when they are read from a field or an element (e.g., `let w = t.1;`), or when they are one of more values (e.g., `p` after `if k > 0 { p = P { v: 3 }; }`, copied as the lub of them), while a reference to one of their fields or elements (e.g., `&mut t.0`) points to it: the heap is LiSA's field-sensitive one, extended by `RustPointBasedHeap` so that such references are not copied as values.
The results are put under the `rust-lisa/output` folder: the analysis report (`report.json`), the analysis results of each CFG in JSON and an HTML view of the CFGs with their results.

You can list all the Gradle tasks with
```bash
./gradlew tasks --all
```

# 🧪 Tests
Each test is a folder of `rust-lisa/rust-testcases` with a Rust program and the expected results:
- `cfg/*`: the CFGs built from the program, with no analysis;
- `analysis/*`: the results of the analysis with the field-sensitive point-based heap, intervals and inferred types, with the modular worst-case interprocedural analysis, where calls return an unknown value (e.g., `references-*` and `raw-pointers` for references and pointers to local variables, and `field-copies` for values and references read from fields);
- `interprocedural/*`: the results of the analysis run by RustLiSA, with the same domain and the context-sensitive interprocedural analysis (e.g., `mut-reference-parameter`, `struct-references` and `field-references` for references passed to functions and methods, `joined-copies` for values copied when they are one of more values, `external-paths` for functions and constants outside the crate, `external-names` for functions outside the crate called by their names, `external-types` for types and traits outside the crate, `unknown-receivers` for methods called on values of types outside the crate, `imported-variants` for variants of enums imported by `use` declarations, `root-functions` for functions of the crate root with the names of associated functions of types and traits, `function-values` for functions passed and called as values, `impl-trait` for types implementing a trait, `trait-objects` for trait objects, and `nested-imports` for nested groups of `use` declarations).

The actual results are dumped in `rust-lisa/rust-outputs` (ignored by git) and compared with the expected ones.
```bash
cd rust-lisa
./gradlew test                                              # all the tests
./gradlew test --tests "it.unipr.frontend.cfg.RustCFGMatch" # a single test class
```
To regenerate the expected results after an intentional change, temporarily uncomment `conf.forceUpdate = true;` in `TestHelpers`, run the tests and review the changes to `rust-testcases` before committing them.

# 🗂 Project structure
| Package | Content |
|---|---|
| `it.unipr` | `RustLiSA`, the entry point |
| `it.unipr.frontend` | `RustFrontend` and the visitors that build the CFGs, the Rust type system and language features |
| `it.unipr.cfg.expression` | Rust-specific expressions |
| `it.unipr.cfg.statement` | Rust-specific statements |
| `it.unipr.cfg.type` | Rust types |
| `it.unipr.cfg.program` | Rust CFGs, code member descriptors, enum and trait units |
| `it.unipr.cfg.utils` | helpers used by the visitors |
| `it.unipr.rust.antlr` | Rust parser, generated at build time from the grammar in `src/main/antlr/Rust.g4` |

# 🎯 Contribute
Before every commit it is necessary to open a new branch with
```bash
git checkout -b <branch-name>
```
then you can start committing on that branch.
Once you have finished, format the code with [Spotless](https://github.com/diffplug/spotless) and check that the build, the tests and [Checkstyle](https://checkstyle.org/) pass, as the pull request workflow does:
```bash
cd rust-lisa
./gradlew spotlessApply
./gradlew build checkCodeStyle
```
and commit every change made to the files. The code is indented with tabs.

After that, you can open a Pull Request, marking the reviewers and adding tags about the PR, also with a short description.

# :rocket: Next steps
 - complete compilation from Rust constructs to LiSA control-flow graph nodes
 - complete `semantics` methods of Rust control-flow graph nodes
 - integrate [APRON](https://github.com/antoinemine/apron) for numerical analyses
