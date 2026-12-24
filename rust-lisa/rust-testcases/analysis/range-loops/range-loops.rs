// the variable of a for loop over a range of integers is in the range, whose
// bounds are the ones it is built with

fn main() {
    let mut a = 0;
    for i in 0..10 {
        a = i; // 9
    }
    let n = 5 as usize;
    let mut b = 0;
    for i in 1..n {
        b = !i; // a usize
    }
    let mut k = 10;
    let mut f = 0;
    for i in 0..k {
        k = 20;
        f = i; // 9, as the range ends at 10
    }
    let mut g = 0;
    for i in 0..3 {
        for j in i..4 {
            g = j; // 3
        }
    }
    let r = 2..7;
    let s = r.end - r.start; // 5
    let mut e = 0;
    let mut h = 0;
    for i in r {
        if i == 6 {
            e = 1;
        }
        if i == 7 {
            h = 1;
        }
    }
    let mut d = 0;
    for _i in 5..3 {
        d = 1;
    }
    let z = 1;
}
