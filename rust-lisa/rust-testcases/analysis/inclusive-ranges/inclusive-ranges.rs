// the variable of a for loop over an inclusive range of integers is in the
// range, whose end is included, and inclusive ranges are also slicing indexes
// and patterns

fn main() {
    let mut a = 0;
    for i in 0..=10 {
        a = i; // 10
    }
    let n = 5 as usize;
    let mut b = 0;
    for i in 1..=n {
        b = !i; // a usize
    }
    let mut c = 0;
    for i in 3..=3 {
        c = i; // 3
    }
    let mut u: u8 = 250;
    for i in 250..=u8::MAX {
        u = i; // 255, with no overflow
    }
    let r = 2..=7;
    let mut e = 0;
    let mut h = 0;
    for i in r {
        if i == 7 {
            e = 1;
        }
        if i == 8 {
            h = 1;
        }
    }
    let mut d = 0;
    for _i in 5..=3 {
        d = 1;
    }

    // slices from the first element are views of the array
    let mut w = [1, 2, 3];
    let p = &mut w[..=1];
    p[1] = 20;
    let q = &mut w[0..=2];
    q[2] = 30;
    let s = w[1] + w[2]; // 50

    let m = 9;
    let mut t = 0;
    match m {
        0..=3 => t = 1,
        4..=9 => t = 2,
        _ => t = 3,
    }
    let z = 1;
}
