// the variable of a for loop over a range of integers with no end is not below
// its start (an overflow, that panics in debug builds, is not modeled)

fn main() {
    let mut a = 5;
    for i in 5.. {
        a = i;
        if i > 10 {
            break;
        }
    }
    let n = 3 as usize;
    let mut b = n;
    for i in n.. {
        b = i; // a usize
        if i == 8 {
            break;
        }
    }
    let r = 2..;
    let s = r.start; // 2
    let mut c = 0;
    let mut d = 0;
    for i in r {
        if i < 2 {
            c = 1;
        }
        if i >= 100 {
            d = 1;
            break;
        }
    }
    let z = 1;
}
