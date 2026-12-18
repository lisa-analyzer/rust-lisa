fn main() {
	let a = 300 as u8; // 44
	let b = 200 as i8; // -56
	let c = -1 as u8; // 255
	let d = 5000000000 as u32; // 705032704
	let e = 3.7 as i32; // 3
	let f = -2.5 as i32; // -2
	let g = 1e10 as i32; // 2147483647
	let h = 2 as f64; // 2
	let i = true as i32; // 1
	let j = 'A' as u8; // 65
	let k = 97u8 as char; // 'a'
	let x = 300;
	let l = x as u8; // [0, 255]
	let y = 7;
	let m = y as u8; // 7
	let n = m + 1; // 8
	let z: i64 = 5;
	let o = z as i32; // 5
	let fl = 3.7;
	let p = fl as i32; // [3, 4]
	let q = p + 1; // [4, 5]
}
