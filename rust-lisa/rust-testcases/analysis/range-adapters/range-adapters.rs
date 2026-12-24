// a range reversed, or stepped by an amount, yields some of the integers of the
// range

fn main() {
    let mut a = 0;
    for i in (0..10).rev() {
        a = i;
    }
    let mut b = 0;
    for i in (0..=20).step_by(5) {
        b = i;
    }
    let r = (1..4).rev();
    let mut c = 1;
    let mut d = 0;
    for i in r {
        c = i;
        if i == 4 {
            d = 1;
        }
    }
    let mut e = 3;
    for i in (3..).step_by(2) {
        e = i;
        if i > 9 {
            break;
        }
    }
    let z = 1;
}
