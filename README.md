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
The file is the crate root: its modules, declared inline (`mod m { .. }`) or in their own files (`mod m;`, that is `m.rs` or `m/mod.rs` next to it), are analyzed with it. A module is a LiSA `CodeUnit` named after its path (e.g., `geometry::shapes`), and so are its structs, enums and traits (e.g., `geometry::Point`); names are resolved through `use` declarations, `self`, `super` and `crate`, also the variants of the enums of the crate (e.g., `Red` and `Circle(r)`, as values and as patterns, after `use Color::*;` or `use Shape::Circle;`).

RustLiSA runs an analysis with a field-sensitive point-based heap (one abstract location for each allocation site, with one value for each field), intervals (LiSA's ones, with the integer divisions, remainders and shifts of Rust: `RustNumericInterval`) and inferred types, with the RTA call graph and a fully context-sensitive interprocedural analysis (`RustEntryStateContextBasedAnalysis`).
A recursive call is analyzed as a normal call while the values of its parameters are new (e.g., `fact(4)` is analyzed as `fact(3)`, `fact(2)` and `fact(1)`), up to 200 calls of the same function on the call stack and 1000 calls of each function, and the recursion is then solved with a fixpoint (e.g., `fact(n)` with an unknown `n`).
Calls to code that is not in the program (e.g., `println!`, functions declared in `extern` blocks, or functions outside the crate that are not modeled, such as `std::mem::swap(&mut a, &mut b)`, `swap(&mut a, &mut b)` after `use std::mem::swap;` or `use std::mem::*;`, `drop(x)` of the prelude, or `i32::from_be(x)`) return an unknown value of their declared type (LiSA's `ReturnTopPolicy`), even if a module of the crate declares a function with the same name, and the constants outside the crate that are not modeled (e.g., `std::f64::consts::PI`) are unknown values.
Some functions, methods and constants outside the crate are modeled by the library specifications in `rust-lisa/src/main/resources/rust-libraries`, where a `library` holds the functions of a module (e.g., `library std.cmp` for `std::cmp`) and a `class` the methods and the constants of a primitive type (e.g., `class i32`), each method implemented by a LiSA native construct (package `it.unipr.libraries`):
- `std::cmp::max` and `std::cmp::min`, and the `max` and `min` methods of `Ord` on the integers (e.g., `a.max(b)` or `i32::max(a, b)`): LiSA's `NumericMax` and `NumericMin` for two integers (e.g., `max(v, 3)` is `[3, 5]` when `v` is `[1, 5]`), and either of the two values for values of other types (e.g., `r.max(s)` with `r, s: &i32`, that is the `max` of `&i32`, yields one of the two references);
- `abs` of the signed integer types and `pow` of the integer types (e.g., `x.abs()`, `i32::abs(x)` or `x.pow(2)`): the power with a constant exponent is the product of that many copies of the base (e.g., `x * x`, which intervals evaluate as the product of two independent values: `[-6, 9]` for `x` in `[-3, 2]`), and an unknown value of the type of the base with any other exponent;
- `abs`, `max` and `min` of `f32` and `f64` (e.g., `x.abs()` or `x.max(y)`), where NaN is not modeled, as for the other floating point operations (and intervals bound a floating point value by integers: `-2.5` is in `[-3, -2]`);
- the constants `MIN`, `MAX` and `BITS` of the integer types (e.g., `i32::MAX`, `u8::MIN` or `u32::BITS`), which are read as their values, as the constants of the crate initialized by a literal (LiSA's `ConstantGlobal`), with `isize` and `usize` of a 64-bit target; intervals read a value that does not fit in 64 bits (e.g., `u64::MAX`, or the ones of `i128` and `u128`) as an unknown value, as they do for such a literal.

The value of a constant is written after `default` (e.g., `field MAX type ...RustI32Type::INSTANCE default 2147483647`), and it is checked against the range of the type when the specification is read.
The methods `abs` and `pow` are also called through references to their receiver, which are dereferenced as `*r` is (e.g., `r.abs()` with `r: &i32` or `r: &&i32`, `rm.abs()` with `rm: &mut i32`, or `(&p.v).abs()`), as Rust does when the reference has no such method; raw pointers are not dereferenced. In the same way, the operands of the operators that are references to numbers, booleans or characters are dereferenced, as Rust implements the arithmetic, bitwise and logical operators for the references to the numbers and to the booleans, and compares two references by the values they refer to (e.g., `r + 1` is `*r + 1`, `-r` is `-*r` and `r < &3` is `*r < 3` with `r: &i32`, and `!b` is `!*b` with `b: &bool`); a value that might not be a reference (e.g., an unknown value) is not dereferenced, and a string literal (a `&str`) is an operand as it is. The opposite of a number has its type (e.g., `&-8` refers to an integer, so `t.abs()` is `8` with `t: &i32 = &-8`), and `!` is the bitwise complement of an integer (e.g., `!(5 as u8)` is `250` and `!(5 as i32)` is `-6`), which is an unknown value when the size of its type is not known (e.g., `!x` after `let x: u8 = 5;`, as the type of the value of an integer literal is not inferred); `-` and `!` on a value of any other type (e.g., `-p` on a struct implementing `Neg`) yield an unknown value, as operator overloading is not modeled. For the same reason, a binary operator with an operand that is a struct, an enum value, a tuple or an array, or a reference to one of them, yields an unknown value (e.g., `p + 1` with `impl Add<i32> for P`, `p == q` with `#[derive(PartialEq)]`, `t == (1, 2)`, or `k == Color::Red`), and so both branches of a comparison of such values are taken; the effects that the method of the operator might have are not modeled. An integer division is rounded toward zero (e.g., `7 / 2` is `3` and `-7 / 2` is `-3`), and its remainder has the sign of the dividend (e.g., `7 % 2` is `1` and `-7 % 2` is `-1`, while `n % 4` is in `[-3, 3]` with `n` in `[-9, 6]`), and the one of floating point values is bounded in the same way (e.g., `x % 2.0` is in `[0, 2]` with `x` in `[7, 8]`, as intervals bound a floating point value by integers); an integer division by zero makes the program panic, so that only the executions with the other divisors go on (e.g., `7 / k` is in `[1, 7]` with `k` in `[0, 5]`). A floating point division by zero does not panic, and yields an infinity (e.g., `7.0 / 0.0`, while `7.0 / -0.0` is minus infinity) or NaN (e.g., `0.0 / 0.0`, as the remainder by zero, `x % 0.0`); as NaN and the sign of zero are not modeled, the division and the remainder of floating point values are unknown when the divisor might be zero (e.g., `x / k` with `k` in `[0, 5]`, or `x / 0.5`, as `0.5` is in `[0, 1]`) or when they might be NaN because of an infinity (e.g., `y / y` and `y % 2.0` with `y` unbounded). A strict comparison of floating point values is assumed as the non-strict one (e.g., `x < 1.0` gives `x <= 1.0`, as it holds with `x` being `0.5`), while the one of integers excludes its bound (e.g., `i < 1` gives `i <= 0`); as both operands of a comparison have the same type, a comparison is of floating point values only if both operands might be (e.g., `n > 1` compares integers even if `n` is unknown). A floating point literal is the nearest value of its type, `f32` with the suffix `f32` and `f64` otherwise (e.g., `16777217.0f32` is `16777216`, while `16777217.0` is `16777217`), and one out of the range of its type (an infinity, e.g., `1e400` with `#[allow(overflowing_literals)]`) is an unknown value; the results of the operations on floating point values are not rounded to the values of their type (e.g., `1e16 + 1.0` is `10000000000000001`, while it is `1e16` in Rust). An integer is shifted by an integer of any type, yielding an integer of the type of the shifted one (e.g., `x << y` is a `u8` with `x: u8` and `y: i32`). The shift to the right is rounded down, as an arithmetic shift (e.g., `5 >> 1` is `2` and `-5 >> 1` is `-3`), the powers of two of the shifts are exact for any amount (e.g., `w << 40` is `1099511627776` with `w: i64 = 1`), and a negative amount makes the program panic, so that only the executions with the other amounts go on; as integer overflows are not modeled, an amount of at least the bits of the shifted integer (which panics in debug builds) is not excluded.
A library is added to the program when the code refers to its module (e.g., `std::cmp::max(a, b)`, `cmp::max(a, b)` after `use std::cmp;`, or `max(a, b)` after `use std::cmp::max;` or `use std::cmp::*;`), and a class when the code refers to its type (e.g., `i32::abs(x)`) or calls a method with the name of one of its methods (e.g., `x.abs()`), so that the programs that use no model are unchanged; a module of the crate with the path of a library is not replaced by it. An integer value whose type is not inferred (e.g., `x` in `let x: i64 = -3;`) has the methods of `i32`, as Rust does for an integer literal with no other constraint. The integers are unbounded, as for the other integer operations: the overflows (e.g., `i32::MIN.abs()`) are not modeled, which is sound for the programs where they panic (debug builds). A floating point value whose type is not inferred has the methods of `f64`. A method that is not modeled (e.g., `sqrt` or `powi` of `f64`, or `clamp` of `Ord`) returns an unknown value.
A method call whose receiver might be of a type with no such method in the program (e.g., `v.len()`, with `v` a `Vec` or an unknown value) is both a call to the methods of the program it is resolved to (e.g., the `len` of a struct of the crate) and a call to code that is not in the program, and its result is the lub of both.
The types outside the crate (e.g., `Vec<i32>`, `String`, `std::collections::HashMap<K, V>` or `Option<T>`) and the type parameters (e.g., `T` in `fn id<T>(x: T) -> T`) stand for any type (LiSA's `Untyped`), and so their values are unknown; a struct or an enum can implement a trait outside the crate (e.g., `impl fmt::Display for Point` or `impl Clone for Point`), whose methods are then methods of the type. An `impl` block can be also for a primitive type, that is, a number, `bool`, `char` or `str` (e.g., `impl Double for i32` or `impl Mul<Point> for i32`): its methods are methods of the class of the type (the one of the library of the type, if there is one, or else a class named after the type, added to the program), called on the values of the type as the methods of the library (e.g., `x.double()` or `i32::double(&x)`), and the type has the default methods of the traits of the crate that it implements; the `impl` blocks for the other types outside the crate (e.g., tuples, arrays, references, `Vec<T>` or type parameters, as in `impl<T: Display> Show for T`) are not supported. The associated types of traits and `impl` blocks (e.g., `type Item;` or `type Item: Clone;` in a trait, and `type Output = Point;` in `impl Neg for Point`) are not modeled, and the paths to them (e.g., `Self::Output`, `T::Item` or `<T as Shape>::Item`) stand for any type, even when their name is the one of a type of the crate; the operators of a type implementing a trait such as `Neg`, `Add` or `PartialEq` are not the calls to its methods (e.g., `-p` and `p + q` are unknown values, while `p.neg()` calls the `neg` of the type), as operator overloading is not modeled.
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
- `analysis/*`: the results of the analysis with the field-sensitive point-based heap, intervals and inferred types, with the modular worst-case interprocedural analysis, where calls return an unknown value (e.g., `references-*` and `raw-pointers` for references and pointers to local variables, `references-operators` for operators on references, and `field-copies` for values and references read from fields, `negation` for the unary minus on numbers and on references to them, `overloaded-operators` for the operators on structs, enum values, tuples and arrays, `shifts` for shifts by integers of other types, `shift-intervals` for the intervals of the shifts, `integer-division` for the integer divisions, `remainders` for the remainders of the divisions, `float-division` for the divisions of floating point values by zero, `float-comparisons` for the strict comparisons of floating point values, and `float-literals` for the values of the floating point literals);
- `interprocedural/*`: the results of the analysis run by RustLiSA, with the same domain and the context-sensitive interprocedural analysis (e.g., `mut-reference-parameter`, `struct-references` and `field-references` for references passed to functions and methods, `joined-copies` for values copied when they are one of more values, `external-paths` for functions and constants outside the crate, `library-models` for functions and methods modeled by libraries (`library-references` for methods called through references, `library-floats` for the ones of the floating point types, `library-constants` for the constants of the integer types, and `library-ord-methods` for the `max` and `min` methods of `Ord`), `external-names` for functions outside the crate called by their names, `external-types` for types and traits outside the crate, `associated-types` for the associated types of traits and `impl` blocks, `unknown-receivers` for methods called on values of types outside the crate, `imported-variants` for variants of enums imported by `use` declarations, `primitive-impls` for `impl` blocks for primitive types, and `root-functions` for functions of the crate root with the names of associated functions of types and traits).

The actual results are dumped in `rust-lisa/rust-outputs` (ignored by git) and compared with the expected ones. `LibraryLoadingTest` checks that the library specifications are read and their models are built.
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
| `it.unipr.libraries` | the models of the code outside the crate, read from the library specifications in `src/main/resources/rust-libraries` |
| `it.unipr.rust.antlr` | Rust parser and parser of the library specifications, generated at build time from the grammars in `src/main/antlr` |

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
