struct Point {
    x: i32,
    y: i32,
}

fn main() {
    // literals, alternatives and negative literals
    let n = 2;
    let mut a = 0;
    match n {
        1 => a = 10,
        2 | 3 => a = 20,
        -1 => a = 30,
        _ => a = 40,
    }

    // bindings and conditions, on a scrutinee that is not a variable
    let mut b = 0;
    match n + 5 {
        m if m > 10 => b = 1,
        m if m > 5 => b = m,
        _ => b = 3,
    }

    // ranges (with the syntax of the grammar) and bindings with @
    let mut c = 0;
    match n {
        0...1 => c = 1,
        k @ 2...9 => c = k * 2,
        _ => c = 3,
    }

    // tuples
    let t = (1, 2);
    let mut d = 0;
    match t {
        (0, y) => d = y,
        (x, 2) => d = x + 100,
        _ => d = 0,
    }

    // structs
    let p = Point { x: 3, y: 4 };
    let mut e = 0;
    match p {
        Point { x: 0, y } => e = y,
        Point { x, y: 4 } => e = x * 10,
        _ => e = 0,
    }

    // references
    let v = 4;
    let r = &v;
    let mut f = 0;
    match r {
        &4 => f = 1,
        &w => f = w,
    }

    // an irrefutable pattern: the arms after it are unreachable
    let mut g = 0;
    match t {
        (x, y) => g = x + y,
        _ => g = 0,
    }
}
