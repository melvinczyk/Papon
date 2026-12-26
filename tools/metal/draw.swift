// Draws the simulator's pictures on the GPU (tools/fight_gpu.py starts one of these for each of its workers, and talks to it):
//   drawer <draw.metal> <folder of what never changes> <the worker's own file> <its size> <W> <H> <out>
// A line in is a picture: {"at": the Frame's place in the file, "to": where the bytes go, "do": [[what, ...], ...]}; a line out says it is there, and what blocked() wants.
import Foundation
import Metal

let A = CommandLine.arguments
let W = Int(A[5])!, H = Int(A[6])!, OUT = Int(A[7])!
func die(_ s: String) -> Never { FileHandle.standardError.write((s + "\n").data(using: .utf8)!); exit(1) }
guard let dev = MTLCreateSystemDefaultDevice(), let queue = dev.makeCommandQueue() else { die("no GPU") }

func mapped(_ path: String, _ size: Int? = nil) -> MTLBuffer {
    let fd = open(path, size == nil ? O_RDONLY : O_RDWR)
    if fd < 0 { die("cannot open " + path) }
    var st = stat()
    fstat(fd, &st)
    let page = Int(getpagesize()), n = (max(size ?? Int(st.st_size), 1) + page - 1) / page * page
    guard let p = mmap(nil, n, size == nil ? PROT_READ : PROT_READ | PROT_WRITE, MAP_SHARED, fd, 0), p != MAP_FAILED, let b = dev.makeBuffer(bytesNoCopy: p, length: n, options: .storageModeShared) else { die("cannot map " + path) }
    close(fd)
    return b
}

let lib: MTLLibrary
do { lib = try dev.makeLibrary(source: String(contentsOfFile: A[1], encoding: .utf8), options: nil) } catch { die("\(error)") }
let S = A[2]
let atlas = mapped(S + "/atlas.bin"), table = mapped(S + "/table.bin"), lens = mapped(S + "/lens.bin")
let own = mapped(A[3], Int(A[4])!)
var sets: [String: (MTLBuffer, MTLBuffer)] = [:]
for f in try! FileManager.default.contentsOfDirectory(atPath: S) where f.hasPrefix("set_") && f.hasSuffix("_v.bin") {
    let n = String(f.dropFirst(4).dropLast(6))
    sets[n] = (mapped(S + "/" + f), mapped(S + "/set_" + n + "_q.bin"))
}
let info = try! JSONSerialization.jsonObject(with: Data(contentsOf: URL(fileURLWithPath: S + "/info.json"))) as! [String: Any]
var lensSize = (info["lens"] as! [Int]).map { Int32($0) }

let FORMATS: [MTLPixelFormat] = [.rgba16Float, .r32Float, .r32Float, .r32Float]
func pipe(_ v: String, _ f: String) -> MTLRenderPipelineState {
    let d = MTLRenderPipelineDescriptor()
    d.vertexFunction = lib.makeFunction(name: v)
    d.fragmentFunction = lib.makeFunction(name: f)
    for (i, p) in FORMATS.enumerated() { d.colorAttachments[i].pixelFormat = p }
    do { return try dev.makeRenderPipelineState(descriptor: d) } catch { die("\(v): \(error)") }
}
func kern(_ n: String) -> MTLComputePipelineState {
    do { return try dev.makeComputePipelineState(function: lib.makeFunction(name: n)!) } catch { die("\(n): \(error)") }
}
func texture(_ f: MTLPixelFormat, _ u: MTLTextureUsage) -> MTLTexture {
    let d = MTLTextureDescriptor.texture2DDescriptor(pixelFormat: f, width: W, height: H, mipmapped: false)
    d.usage = u
    d.storageMode = .private
    return dev.makeTexture(descriptor: d)!
}
let quadP = pipe("quadV", "quadF"), manyP = pipe("manyV", "quadF"), setP = pipe("setV", "quadF"), glowP = pipe("glowV", "glowF"), wholeP = pipe("wholeV", "wholeF")
let countK = kern("countK"), fogK = kern("fogK"), blurK = kern("blurK"), bokehK = kern("bokehK"), lastK = kern("lastK")
let targets = FORMATS.map { texture($0, [.renderTarget, .shaderRead]) }
var sharp = texture(.rgba16Float, [.shaderRead, .shaderWrite]), spare = texture(.rgba16Float, [.shaderRead, .shaderWrite]), half = texture(.rgba16Float, [.shaderRead, .shaderWrite]), soft = texture(.rgba16Float, [.shaderRead, .shaderWrite])
let much = texture(.r32Float, [.shaderRead, .shaderWrite]), much2 = texture(.r32Float, [.shaderRead, .shaderWrite]), much3 = texture(.r32Float, [.shaderRead, .shaderWrite])
let counts = dev.makeBuffer(length: 16, options: .storageModeShared)!

struct Whole { var what: Int32 = 0, n: Float = 0, x: Float = 0, y: Float = 0; var a = SIMD4<Float>(), b = SIMD4<Float>() }
struct Blur { var way = SIMD2<Int32>(), r: Int32 = 0, sigma: Float = 0 }

func over(_ c: MTLComputeCommandEncoder, _ k: MTLComputePipelineState, _ w: Int, _ h: Int) {
    c.setComputePipelineState(k)
    c.dispatchThreads(MTLSize(width: w, height: h, depth: 1), threadsPerThreadgroup: MTLSize(width: k.threadExecutionWidth, height: k.maxTotalThreadsPerThreadgroup / k.threadExecutionWidth, depth: 1))
}
func blur(_ c: MTLComputeCommandEncoder, _ from: MTLTexture, _ by: MTLTexture, _ to: MTLTexture, _ sigma: Float) {
    let r = (Int((sigma * 8 + 1).rounded()) | 1) / 2                     // (cv2's own reach for a float picture)
    var w = (0...r).map { exp(-Float($0 * $0) / (2 * sigma * sigma)) }
    let all = w[0] + 2 * w.dropFirst().reduce(0, +)
    w = w.map { $0 / all }
    for (a, b, way) in [(from, by, SIMD2<Int32>(1, 0)), (by, to, SIMD2<Int32>(0, 1))] {
        var u = Blur(way: way, r: Int32(r), sigma: sigma)
        c.setTexture(a, index: 0)
        c.setTexture(b, index: 1)
        c.setBytes(&u, length: MemoryLayout<Blur>.stride, index: 0)
        c.setBytes(w, length: w.count * 4, index: 1)
        over(c, blurK, W, H)
    }
}

print("ready " + dev.name)
fflush(stdout)
while let line = readLine() {
    autoreleasepool {
        guard let j = try? JSONSerialization.jsonObject(with: line.data(using: .utf8)!) as? [String: Any], let frame = j["at"] as? Int, let to = j["to"] as? Int, let all = j["do"] as? [[Any]] else { die("what? " + line.prefix(200)) }
        func num(_ v: Any) -> Int { (v as! NSNumber).intValue }
        func flt(_ v: Any) -> Float { (v as! NSNumber).floatValue }
        let cb = queue.makeCommandBuffer()!
        let pass = MTLRenderPassDescriptor()
        for (i, t) in targets.enumerated() {
            pass.colorAttachments[i].texture = t
            pass.colorAttachments[i].loadAction = .clear
            pass.colorAttachments[i].storeAction = i == 3 ? .dontCare : .store
            pass.colorAttachments[i].clearColor = i == 0 ? MTLClearColor(red: 0, green: 0, blue: 0, alpha: 1) : MTLClearColor(red: 1e9, green: 0, blue: 0, alpha: 0)
        }
        let e = cb.makeRenderCommandEncoder(descriptor: pass)!
        e.setCullMode(.none)
        e.setVertexBuffer(own, offset: frame, index: 0)
        for c in all {
            switch c[0] as! String {
            case "quads", "many":                                       // first quad's places (P, UV, C, T), how many, (instances' place, how many)
                let many = c[0] as! String == "many"
                e.setRenderPipelineState(many ? manyP : quadP)
                for i in 0..<4 { e.setVertexBuffer(own, offset: num(c[1 + i]), index: 1 + i) }
                e.setVertexBuffer(table, offset: 0, index: 5)
                e.setFragmentBuffer(atlas, offset: 0, index: 0)
                if many { e.setVertexBuffer(own, offset: num(c[6]), index: 6) }
                e.drawPrimitives(type: .triangle, vertexStart: 0, vertexCount: num(c[5]) * 6, instanceCount: many ? num(c[7]) : 1)
            case "set":                                                 // its name, the ruin's clock, runs of its quads
                guard let s = sets[c[1] as! String] else { die("no set " + (c[1] as! String)) }
                var now = flt(c[2])
                e.setRenderPipelineState(setP)
                e.setVertexBuffer(s.0, offset: 0, index: 1)
                e.setVertexBuffer(s.1, offset: 0, index: 2)
                e.setVertexBytes(&now, length: 4, index: 3)
                e.setVertexBuffer(table, offset: 0, index: 5)
                e.setFragmentBuffer(atlas, offset: 0, index: 0)
                let runs = c[3] as! [Any]
                for i in stride(from: 0, to: runs.count, by: 2) { e.drawPrimitives(type: .triangle, vertexStart: num(runs[i]) * 6, vertexCount: num(runs[i + 1]) * 6) }
            case "glows":
                e.setRenderPipelineState(glowP)
                e.setVertexBuffer(own, offset: num(c[1]), index: 1)
                e.drawPrimitives(type: .triangle, vertexStart: 0, vertexCount: 6, instanceCount: num(c[2]))
            case "whole":
                var w = Whole(what: Int32(num(c[1])))
                if c.count > 2 {
                    let v = (2..<c.count).map { flt(c[$0]) }
                    w.n = v[0]
                    w.a = SIMD4(v[1], v[2], v[3], 0)
                    if v.count > 4 { w.b = SIMD4(v[4], v[5], v[6], 0) }
                }
                e.setRenderPipelineState(wholeP)
                e.setFragmentBytes(&w, length: MemoryLayout<Whole>.stride, index: 0)
                e.setFragmentBuffer(own, offset: frame, index: 1)
                e.drawPrimitives(type: .triangle, vertexStart: 0, vertexCount: 3)
            default: die("what is \(c[0])?")
            }
        }
        e.endEncoding()
        memset(counts.contents(), 0, 16)
        let c = cb.makeComputeCommandEncoder()!
        c.setTexture(targets[2], index: 0)
        c.setBuffer(own, offset: frame, index: 0)
        c.setBuffer(counts, offset: 0, index: 1)
        over(c, countK, W / 4, H / 4)
        var now = targets[0]
        if !(j["black"] as! Bool) {
            for (i, t) in [targets[0], targets[1], sharp, much].enumerated() { c.setTexture(t, index: i) }
            c.setBuffer(own, offset: frame, index: 0)
            over(c, fogK, W, H)
            now = sharp
            if j["bokeh"] as! Bool {
                blur(c, much, much3, much2, 1.5)
                for k: Float in [1.0, 2.5, 5.0] {
                    var s = k * Float(H) / 540
                    blur(c, now, half, soft, s)
                    let next = now === sharp ? spare : sharp
                    for (i, t) in [now, soft, much2, next].enumerated() { c.setTexture(t, index: i) }
                    c.setBytes(&s, length: 4, index: 0)
                    over(c, bokehK, W, H)
                    now = next
                }
            }
            let b = flt(j["blur"]!)
            if b > 0 {
                blur(c, now, half, soft, b)
                now = soft
            }
        }
        c.setTexture(now, index: 0)
        c.setBuffer(own, offset: frame, index: 0)
        c.setBuffer(own, offset: to, index: 1)
        c.setBuffer(lens, offset: 0, index: 2)
        c.setBytes(&lensSize, length: 8, index: 3)
        over(c, lastK, OUT, H * OUT / W)
        c.endEncoding()
        cb.commit()
        cb.waitUntilCompleted()
        if let x = cb.error { die("\(x)") }
        let n = counts.contents().bindMemory(to: UInt32.self, capacity: 4)
        print("ok \(n[0]) \(n[1]) \(n[2]) \(n[3]) \(Int((cb.gpuEndTime - cb.gpuStartTime) * 1e6))")
        fflush(stdout)
    }
}
