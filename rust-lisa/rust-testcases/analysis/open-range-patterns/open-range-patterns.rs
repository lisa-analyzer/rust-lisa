// range patterns with no start or no end match the values up to their end, or
// from their start

fn main() {
    let n = 7;
    let mut a = 0;
    match n {
        ..=0 => a = 1,
        1..5 => a = 2,
        5.. => a = 3,
    }
    let m = -2;
    let mut b = 0;
    match m {
        ..0 => b = 1,
        0.. => b = 2,
    }
    let k = 10;
    let mut c = 0;
    if let 11.. = k {
        c = 1;
    }
    let mut d = 0;
    if let ..=10 = k {
        d = 1;
    }
    let mut e = 0;
    if let ..10 = k {
        e = 1;
    }
    let z = 1;
}
