use std::fmt;

mod a {
    use std::collections::HashMap;

    // the HashMap of the standard library, not the one of the crate
    pub fn size(h: &HashMap<i32, i32>) -> i32 {
        1
    }
}

struct HashMap {
    n: i32,
}

struct P {
    x: i32,
    names: Vec<String>,
}

// traits outside the crate
impl fmt::Display for P {
    fn fmt(&self, f: &mut fmt::Formatter) -> fmt::Result {
        write!(f, "{}", self.x)
    }
}

impl Clone for P {
    fn clone(&self) -> P {
        P { x: self.x + 1, names: Vec::new() }
    }
}

// a type parameter
fn id<T>(x: T) -> T {
    x
}

fn count(v: &mut Vec<i32>, k: i32) -> i32 {
    v.push(k);
    k
}

fn main() {
    // types outside the crate: their values are unknown
    let mut v: Vec<i32> = Vec::new();
    let s: String = String::from("a");
    let h: std::collections::HashMap<i32, i32> = std::collections::HashMap::new();

    let a = count(&mut v, 2); // 2
    let b = a::size(&h); // 1
    let c = id(5); // 5
    let p = P { x: 1, names: Vec::new() };
    let q = p.clone();
    let d = q.x; // 2
}
