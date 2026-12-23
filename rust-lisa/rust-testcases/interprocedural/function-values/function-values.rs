struct Op {
    run: fn(i32) -> i32,
}

fn f(k: i32) -> i32 {
    k + 100
}

fn double(k: i32) -> i32 {
    k * 2
}

fn apply(g: fn(i32) -> i32, x: i32) -> i32 {
    g(x)
}

fn twice<F: Fn(i32) -> i32>(f: F, x: i32) -> i32 {
    f(f(x))
}

fn main() {
    let a = apply(double, 3); // 6
    let b = twice(double, 3); // 12, not f(f(3))
    let mut d = 0;
    {
        let f: fn(i32) -> i32 = double;
        d = f(1); // 2
    }
    let c = f(1); // 101, as the variable is out of scope
    let o = Op { run: double };
    let e = (o.run)(4); // 8
}
