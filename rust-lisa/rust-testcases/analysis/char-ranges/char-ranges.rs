// the variable of a for loop over a range of characters is in the range

fn main() {
    let mut a = 'a';
    for c in 'a'..='e' {
        a = c;
    }
    let mut v = 0;
    let mut w = 0;
    for c in 'a'..'e' {
        if c == 'd' {
            v = 1;
        }
        if c == 'e' {
            w = 1;
        }
    }
    let z = 1;
}
