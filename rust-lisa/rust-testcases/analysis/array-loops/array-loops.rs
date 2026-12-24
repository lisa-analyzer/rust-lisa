// the variable of a for loop over an array of numbers, booleans or characters
// is any of its elements, also when the array is changed in the body, as the
// loop goes over a copy of it, and the elements of an array are integers also
// when they have no suffix

fn main() {
    let mut w = [1, 2, 3];
    let mut s = 0;
    let mut m = 0;
    let y = m + w[2]; // 3
    for e in w {
        w[0] = 9;
        s = s + e;
        m = e;
    }
    let x = s + w[1]; // 8
    let mut n = 0;
    for mut e in [4u8, 5u8] {
        e = e + 1;
        n = !e; // 249
    }
    let mut c = 0;
    let mut d = 0;
    for b in [true, false] {
        if b {
            c = 1;
        } else {
            d = 1;
        }
    }
    let mut k = 'a';
    for ch in ['x', 'y'] {
        k = ch; // 'y'
    }
    let mut z = 0;
    for e in [7; 3] {
        z = e; // 7
    }
    let r = 1;
}
