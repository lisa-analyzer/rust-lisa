// empty arrays, where a loop over one of them might run or not, as the
// analysis does not know their elements

fn main() {
    let e: [i32; 0] = [];
    let mut s = 0;
    for _x in e {
        s = 1;
    }
    let f = [];
    let g: [u8; 0] = f;
    let r = s + 2; // 2
}
