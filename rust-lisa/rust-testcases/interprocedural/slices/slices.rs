fn first(s : &[i32]) -> i32 {
	s[0]
}

fn zero(s : &mut [i32]) {
	s[0] = 0;
}

fn main() {
	// arrays are coerced to slices
	let arr = [1, 2, 3];
	let a = first(&arr); // 1

	let mut v = [4, 5, 6];
	zero(&mut v);
	let b = v[0]; // 0

	// slices from the first element are views of the array
	let mut w = [7, 8, 9];
	let all = &w[..];
	let c = first(all); // 7
	zero(&mut w[..2]);
	let d = w[0]; // 0
	let r = &mut w[0..2];
	r[1] = 20;
	let e = w[1]; // 20

	// other slices are unknown
	let tail = &arr[1..];
	let f = tail[0];
}
