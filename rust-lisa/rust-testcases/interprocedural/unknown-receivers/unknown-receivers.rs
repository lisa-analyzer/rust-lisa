struct S {
    n: i32,
}

impl S {
    fn len(&self) -> usize {
        100
    }

    fn get(&self) -> i32 {
        self.n
    }
}

fn main() {
    // methods outside the crate: unknown values, not the len of S
    let v: Vec<i32> = Vec::new();
    let a = v.len(); // unknown
    let w = String::from("ab");
    let b = w.len(); // unknown

    // methods of S
    let s = S { n: 7 };
    let c = s.len(); // 100
    let r = &s;
    let d = r.get(); // 7
}
