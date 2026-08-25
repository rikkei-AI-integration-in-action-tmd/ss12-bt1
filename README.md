BÀI 1: PHÂN TÍCH VÀ LỰA CHỌN PHƯƠNG THỨC TRUYỀN TẢI (TRANSPORT) CHO MCP SERVER

1. MA TRẬN SO SÁNH CHI TIẾT GIỮA STDIO TRANSPORT VÀ SSE TRANSPORT

1.1. Tiêu chí 1: Kênh truyền thông vật lý (Physical Communication Channel)
- Stdio Transport (Standard Input/Output):
  + Sử dụng các luồng I/O chuẩn của hệ điều hành (Standard Input - stdin, Standard Output - stdout) được gắn liền với tiến trình con (child process).
  + Cơ chế giao tiếp liên tiến trình trực tiếp (Inter-Process Communication - IPC) thông qua đường ống ẩn (Anonymous Pipes) do tiến trình cha khởi tạo.
  + Không cần mở socket mạng, không cần bind cổng TCP/UDP, không qua Network Stack của hệ điều hành.
- SSE Transport (Server-Sent Events qua HTTP):
  + Sử dụng giao thức HTTP/1.1 hoặc HTTP/2 chạy trên nền tảng mạng TCP/IP.
  + Giao tiếp bất đối xứng hai chiều: Luồng máy chủ đẩy dữ liệu thời gian thực tới máy khách qua luồng Server-Sent Events (SSE channel, content-type: text/event-stream), trong khi máy khách gửi yêu cầu và dữ liệu lên máy chủ qua các yêu cầu HTTP POST tiêu chuẩn.
  + Yêu cầu máy chủ MCP phải khởi tạo Web Server (như Tomcat, Netty), bind cổng mạng cụ thể và lắng nghe kết nối từ xa.

1.2. Tiêu chí 2: Phạm vi triển khai mạng (Network Deployment Scope)
- Stdio Transport:
  + Giới hạn cục bộ (Local Machine Boundary): Chỉ hoạt động trên cùng một hệ điều hành (Host/Container/VM) nơi Client và Server cùng tồn tại.
  + Mô hình tiến trình Cha - Con (Parent-Child Process Lifecycle): Client trực tiếp fork/spawn và quản lý vòng đời khởi động, dừng của tiến trình Server.
  + Không thể kết nối xuyên qua ranh giới mạng, không hỗ trợ giao tiếp giữa các máy chủ từ xa nếu không có lớp bọc mạng trung gian.
- SSE Transport:
  + Triển khai phân tán không biên giới (Distributed Network Scope): Hoạt động trên môi trường mạng cục bộ (LAN), mạng nội bộ đám mây (VPC/Kubernetes) hoặc mạng diện rộng Internet công cộng.
  + Mô hình Client-Server độc lập: MCP Server chạy như một Microservice độc lập, Client kết nối qua địa chỉ URL/Endpoint (ví dụ: https://mcp.partner-logistics.com/sse).
  + Hỗ trợ định tuyến qua API Gateway, Reverse Proxy (Nginx, Envoy), Load Balancer và tường lửa phân tán.

1.3. Tiêu chí 3: Độ trễ và Hiệu năng truyền tải (Latency & Performance Overhead)
- Stdio Transport:
  + Độ trễ siêu thấp (Near-Zero Latency, tính bằng Microseconds): Dữ liệu được ghi thẳng vào bộ đệm bộ nhớ của kernel pipe (In-Memory Buffer), không phát sinh chi phí phân giải DNS, bắt tay TCP (TCP 3-way Handshake), đàm phán TLS/SSL hay đóng gói HTTP Headers.
  + Tối ưu tuyệt đối cho tương tác dòng lệnh và công cụ cục bộ tốc độ cao.
- SSE Transport:
  + Độ trễ cao hơn (Network Latency, tính bằng Milliseconds): Chịu ảnh hưởng bởi độ trễ đường truyền mạng (RTT), độ trễ bắt tay mạng (TLS Handshake), mã hóa/giải mã SSL, đóng gói tiêu đề HTTP (HTTP Header Overhead) và độ trễ chuyển tiếp qua các hop mạng.
  + Tiêu tốn thêm tài nguyên CPU/RAM để duy trì kết nối HTTP keep-alive và hàng đợi SSE buffer.

1.4. Tiêu chí 4: Mức độ phức tạp bảo mật và Xác thực (Security & Auth Overhead)
- Stdio Transport:
  + Bảo mật mặc định cao (Zero Network Attack Surface): Không mở bất kỳ cổng mạng nào ra môi trường bên ngoài, triệt tiêu nguy cơ tấn công dò cổng (Port Scanning), nghe lén đường truyền (Man-In-The-Middle - MITM), hay tấn công từ chối dịch vụ phân tán (DDoS).
  + Phân quyền dựa trên hệ điều hành (OS File & Process Permissions): Kiểm soát quyền thực thi dựa trên User/Group ID của hệ thống tập tin cục bộ. Không cần cơ chế xác thực Token phức tạp.
- SSE Transport:
  + Độ phức tạp bảo mật cao (High Security Overhead): Vì mở cổng mạng ra môi trường từ xa, bắt buộc phải triển khai đầy đủ các lớp phòng thủ:
    - Bắt buộc mã hóa toàn bộ kênh truyền bằng giao thức HTTPS / TLS 1.3.
    - Cơ chế xác thực và phân quyền nghiêm ngặt: Bearer Token (JWT), API Key hoặc mTLS (Mutual TLS) giữa Client và Server.
    - Cấu hình tường lửa, danh sách trắng IP (IP Whitelisting), CORS (Cross-Origin Resource Sharing), Rate Limiting chống tràn request và Web Application Firewall (WAF).


2. LỰA CHỌN PHƯƠNG THỨC TRUYỀN TẢI TỐI ƯU CHO TỪNG KỊCH BẢN VÀ LẬP LUẬN KỸ THUẬT

2.1. Kịch bản A (Local IDE Tooling)
- Đề bài: Tích hợp MCP Server nội bộ (Java) vào IDE Cursor / Antigravity của lập trình viên để đọc database schema PostgreSQL cục bộ và hỗ trợ sinh câu truy vấn SQL an toàn trên máy cá nhân.
- Lựa chọn tối ưu: STDIO TRANSPORT
- Lập luận kỹ thuật chi tiết:
  + Đóng gói cục bộ và quản lý vòng đời tự động: IDE (Cursor/Antigravity) đóng vai trò tiến trình cha trực tiếp khởi chạy tiến trình con Java MCP Server thông qua cấu hình json. Khi lập trình viên đóng IDE, tiến trình Server tự động được thu hồi và giải phóng tài nguyên mà không để lại tiến trình rác hay chiếm giữ cổng mạng.
  + Bảo vệ an toàn tuyệt đối dữ liệu Schema nội bộ: Cơ sở dữ liệu và mã nguồn nằm trên máy cá nhân của lập trình viên. Việc sử dụng Stdio đảm bảo toàn bộ luồng truyền dữ liệu Schema và gợi ý SQL chỉ luân chuyển trong bộ nhớ nội bộ của máy (Local Memory), không mở cổng mạng tránh nguy cơ bị mã độc trong mạng LAN xâm nhập.
  + Độ trễ phản hồi tức thì: Đọc schema và kiểm tra cú pháp SQL yêu cầu tương tác nhanh để phục vụ tính năng gợi ý mã (Autocomplete). Stdio cho tốc độ truyền JSON-RPC gần như tức thì.

2.2. Kịch bản B (Cloud Multi-Tenant Microservices)
- Đề bài: Hệ thống tổng đài CSKH thông minh chạy trên cụm Kubernetes đám mây tập trung cần kết nối tới một MCP Server quản lý thông tin trạng thái xe giao hàng thời gian thực (GPS Tracker) đang chạy độc lập trên máy chủ Cloud của đối tác vận tải bên thứ ba.
- Lựa chọn tối ưu: SSE TRANSPORT
- Lập luận kỹ thuật chi tiết:
  + Giao tiếp xuyên biên giới mạng và tổ chức: Hai hệ thống (Tổng đài CSKH và Đối tác vận tải) chạy trên hai hạ tầng hạ tầng mạng đám mây hoàn toàn tách biệt. SSE qua HTTPS là phương thức duy nhất có khả năng kết nối xuyên qua Internet/VPC Peering và tường lửa doanh nghiệp.
  + Kiến trúc Microservices Đa người dùng (Multi-Tenancy): MCP Server của đối tác là một dịch vụ tập trung phục vụ đồng thời hàng trăm Pods gọi API từ cụm Kubernetes của RikkeiExpress và các đối tác khác. SSE cho phép duy trì kết nối luồng sự kiện phân tán ổn định và mở rộng độc lập (Horizontal Auto-scaling).
  + Kiểm soát an ninh và đối soát phân tán: SSE kết hợp HTTPS hỗ trợ xác thực bằng OAuth2/JWT và API Gateway, cho phép đối tác kiểm soát hạn ngạch (Rate Limiting), ghi vết kiểm toán (Audit Logging) và thu hồi quyền truy cập khi cần thiết.

2.3. Kịch bản C (Local Automated Testing Suite)
- Đề bài: Ứng dụng Spring Boot chạy trên máy tính của kỹ sư kiểm thử (QA Tester) cần tích hợp công cụ đọc/ghi file log kết quả test tự động trực tiếp trên hệ thống thư mục cục bộ (C:/test-reports/) thông qua ChatClient.
- Lựa chọn tối ưu: STDIO TRANSPORT
- Lập luận kỹ thuật chi tiết:
  + Đơn giản hóa hạ tầng kiểm thử cục bộ: QA Tester chỉ cần chạy bộ test suite trên máy cá nhân. Không cần thiết lập hạ tầng Web Server, không cần cấu hình port, không gặp sự cố xung đột cổng (Port Conflict) khi nhiều luồng kiểm thử chạy song song.
  + Quyền truy cập hệ thống tập tin trực tiếp: Stdio kế thừa trực tiếp ngữ cảnh quyền thực thi (Execution Context & File System Privileges) của tài khoản người dùng đang chạy test, giúp thao tác đọc/ghi vào C:/test-reports/ diễn ra tự nhiên, an toàn và đồng nhất.
  + Tinh gọn CI/CD và Local Run: Giúp bộ test suite dễ dàng tích hợp vào quy trình đóng gói Maven/Gradle test mà không phụ thuộc vào việc phải khởi động một background web server trung gian.


3. PHÂN TÍCH RỦI RO VÀ LÃNG PHÍ KHI CHỌN PHƯƠNG THỨC TRUYỀN TẢI NGƯỢC LẠI

3.1. Rủi ro nếu chọn SSE Transport cho Kịch bản A (Local IDE Tooling)
- Xung đột cổng mạng (Port Collision): Nếu MCP Server cấu hình cố định một cổng HTTP (ví dụ: port 8080 hoặc 9090), khi lập trình viên mở nhiều workspace IDE hoặc đang chạy ứng dụng backend khác trùng cổng, MCP Server sẽ bị lỗi Address already in use và sập hoàn toàn.
- Nguy cơ lộ bảo mật trong mạng nội bộ (Security Surface Exposure): Mở cổng HTTP trên máy tính cá nhân nếu không có xác thực chặt chẽ sẽ tạo điều kiện cho các thiết bị khác trong cùng mạng Wi-Fi/LAN quét cổng và đọc trộm database schema hoặc can thiệp vào mã nguồn.
- Lãng phí tài nguyên CPU/RAM: Phải khởi chạy một HTTP Web Server hoàn chỉnh (Tomcat/Netty) và duy trì TCP/HTTP socket chỉ để phục vụ cho một kết nối duy nhất của IDE trên cùng một máy, gây lãng phí bộ nhớ vô ích.
- Quản lý tiến trình phức tạp: Nếu IDE bị tắt đột ngột, tiến trình SSE Server chạy nền có thể bị treo (Zombie Process) và tiếp tục chiếm dụng cổng mạng.

3.2. Rủi ro nếu chọn Stdio Transport cho Kịch bản B (Cloud Microservices)
- Bất khả thi về mặt kiến trúc phân tán (Architectural Impossibility): Stdio Transport yêu cầu Client và Server phải chạy trên cùng một máy chủ vật lý/OS để dùng OS Pipe. Hệ thống tổng đài trên cụm Kubernetes của RikkeiExpress và hệ thống GPS của đối tác đám mây không thể gọi Stdio trực tiếp của nhau qua mạng Internet.
- Phá vỡ mô hình chia sẻ tài nguyên (Multi-Tenant Violation): Stdio là cơ chế 1-1 (Một Client gắn liền một tiến trình Server). Không thể phục vụ mô hình nhiều Pods microservices cùng kết nối tới một server xử lý GPS dùng chung.
- Không thể tích hợp hạ tầng giám sát và bảo mật đám mây: Hoàn toàn mất đi khả năng định tuyến qua Load Balancer, không thể áp dụng Web Application Firewall (WAF), mTLS hay kiểm soát phân quyền tập trung cấp độ API Gateway.

3.3. Rủi ro nếu chọn SSE Transport cho Kịch bản C (Local Automated Testing Suite)
- Khởi động chậm và tăng thời gian thực thi Test: Việc phải khởi động Web Server, chờ bind port và thiết lập kết nối HTTP trước mỗi phiên chạy test làm tăng đáng kể độ trễ của kiểm thử tự động.
- Xung đột tài nguyên trong môi trường kiểm thử song song: Khi chạy kiểm thử song song (Parallel Test Execution) nhiều test worker, mỗi worker cần một port riêng biệt gây phức tạp cực lớn trong việc cấp phát cổng động (Dynamic Port Allocation).
- Rủi ro an toàn dữ liệu file log: Việc mở API HTTP để đọc/ghi file trực tiếp vào ổ đĩa C:/ tiềm ẩn nguy cơ tấn công Path Traversal từ mạng nội bộ nếu cấu hình phân quyền và xác thực endpoint không hoàn hảo.
- Phức tạp hóa môi trường CI/CD: Pipeline CI/CD cần mở thêm port, quản lý tiến trình nền và xử lý timeout mạng thay vì chỉ chạy một tiến trình kiểm thử độc lập, khép kín.
