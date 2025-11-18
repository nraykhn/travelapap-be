# Laporan Praktikum 9 

## 1. Bukti Deployment

Berikut adalah bukti bahwa aplikasi Sidating (BE1, BE2, FE) dan Tugas Individu telah berhasil di-deploy.

### A. Sidating App
**Test Backend 1 (BE1):**
![Bukti Test BE1](./images/[NAMA_FILE_GAMBAR_BE1].png)

**Test Backend 2 (BE2):**
![Bukti Test BE2](./images/[NAMA_FILE_GAMBAR_BE2].png)

**Test Frontend (FE):**
![Bukti Test FE](./images/[NAMA_FILE_GAMBAR_FE].png)

### B. Tugas Individu
**Request Backend (Postman/Bruno):**
![Bukti Request BE Tugas Individu](./images/[NAMA_FILE_GAMBAR_TI_BE].png)

**Halaman Frontend:**
![Bukti Halaman FE Tugas Individu](./images/[NAMA_FILE_GAMBAR_TI_FE].png)

---

## 2. Diagram Pipeline CI/CD (Saat Ini)

![Diagram CI/CD Current](./images/[NAMA_FILE_DIAGRAM_CICD].png)

**Deskripsi Singkat:**


---

## 3. Diagram Pipeline CI/CD (Improvement)

![Diagram CI/CD Improvement](./images/[NAMA_FILE_DIAGRAM_IMPROVEMENT].png)

**Penjelasan Improvement:**


---

## 4. Elastic IP pada EC2

**Mengapa harus dikaitkan?**
AWS EC2 secara default memberikan IP Publik yang dinamis. Jika instance dimatikan (*stop*) dan dinyalakan kembali (*start*), IP Publik tersebut akan berubah. Mengaitkan **Elastic IP** memastikan instance memiliki IP statis (tetap) yang tidak berubah meskipun server di-restart.

**Apa yang terjadi jika tidak pakai Elastic IP?**
Apabila tidak menggunakan Elastic IP, maka setiap kali server EC2 di-restart, IP Publik akan berubah. Akibatnya:
1.  Konfigurasi DNS (Domain) akan rusak dan harus diupdate manual setiap restart.
2.  Konfigurasi CI/CD di GitLab (variabel `SSH_HOST`) akan gagal terhubung karena IP lama sudah tidak valid.

---

## 5. Perbedaan Docker dan Kubernetes

* **Docker:** Adalah *Container Runtime* dan alat *packaging*. Docker fokus pada cara membungkus aplikasi beserta dependensinya menjadi satu unit (Image) dan menjalankannya (Container) secara terisolasi pada satu mesin.
* **Kubernetes (K3s):** Adalah *Container Orchestrator*. Kubernetes fokus pada cara mengelola (management), menjadwalkan (scheduling), dan memelihara ribuan container Docker yang berjalan di banyak server (cluster). Kubernetes menangani *scaling*, *self-healing* (restart otomatis jika crash), dan *networking* antar container.

---

## 6. Proses Pipeline Paling Penting

Menurut saya, proses **Deploy (CD)** adalah yang paling penting dalam konteks praktikum ini.

**Alasannya:** Proses ini menggantikan pekerjaan manual yang rentan kesalahan (*human error*), seperti masuk ke server via SSH, menarik image docker, mematikan container lama, dan menyalakan yang baru. Dengan CD, proses injeksi *Environment Variable* (seperti URL Database dan Password) dilakukan otomatis lewat script, yang mana sebelumnya menjadi sumber masalah utama (*CrashLoopBackOff*) saat konfigurasi manual.

---

## 7. Kegunaan File Konfigurasi Kubernetes

Dalam praktikum ini terdapat 5 file konfigurasi utama:

1.  **`deployment.yaml` (Repo):** Mendefinisikan "Blueprint" aplikasi, seperti image docker apa yang dipakai, berapa jumlah replica (pod), dan port container yang dibuka. Ini memastikan aplikasi selalu berjalan (*Self-healing*).
2.  **`service.yaml` (Repo):** Bertindak sebagai "Pintu Gerbang" internal yang stabil agar Pod bisa diakses oleh Pod lain atau dari luar. Service memberikan IP stabil meskipun Pod di belakangnya mati-hidup berganti IP.
3.  **`ingress.yaml` (Repo):** Mengatur aturan *routing* trafik dari luar (internet) masuk ke dalam cluster. Ini memetakan domain/path (misal `/api`) ke Service yang tepat.
4.  **`secret.yaml` (GitLab CI):** Menyimpan data sensitif seperti Password Database dan JWT Secret Key dalam bentuk terenkripsi (base64). File ini dibuat otomatis saat pipeline berjalan agar password tidak terekspos di repository git.
5.  **`configmap.yaml` (GitLab CI):** Menyimpan konfigurasi non-sensitif seperti URL Database, Port, atau Environment Mode (`SPRING_PROFILES_ACTIVE`). Memisahkan konfigurasi dari kode aplikasi.

---

## 8. Penerapan "Start on Restart"

Tanpa disadari, fitur ini diterapkan sebagai berikut:

* **Docker (Database):** Konfigurasi *start on restart* diterapkan menggunakan flag `restart: always` atau `restart: unless-stopped` pada command `docker run` atau file `docker-compose.yml`. Ini memastikan database otomatis nyala kembali jika server reboot.
* **Kubernetes (Aplikasi):** Di Kubernetes, konsep ini sudah **bawaan (default)** dari resource `Deployment`. Controller Kubernetes selalu memantau "Desired State". Jika kita minta 1 replica, dan server mati lalu nyala lagi, Kubelet akan otomatis menyalakan ulang Pod tersebut untuk memenuhi status yang diinginkan. Kita tidak perlu konfigurasi tambahan, itu adalah fitur native Kubernetes.

---

## 9. Keuntungan Menggunakan Kubernetes

Dibandingkan menjalankan image docker langsung di server, Kubernetes memberikan keuntungan:

* **Self-Healing:** Jika aplikasi crash (seperti error database tadi), Kubernetes otomatis me-restart container tanpa campur tangan manusia.
* **Zero-Downtime Deployment:** Saat update aplikasi, Kubernetes melakukan *Rolling Update* (menyalakan versi baru dulu, baru mematikan versi lama), sehingga user tidak merasakan aplikasi mati.
* **Config Management:** Memudahkan pengelolaan Environment Variable (ConfigMap/Secret) secara terpusat, sehingga tidak perlu hardcode konfigurasi di dalam container.
* **Service Discovery:** Kubernetes memudahkan komunikasi antar servis (BE1 ke BE2) menggunakan nama service (DNS Internal), tidak perlu pusing memikirkan IP Address container yang berubah-ubah.

---

## 10. Tipe Service Kubernetes

Perbedaan ketiga tipe service:
1.  **ClusterIP:** Memberikan IP internal yang hanya bisa diakses dari **dalam** cluster itu sendiri.
2.  **NodePort:** Membuka port spesifik pada IP fisik server (Node) agar bisa diakses dari luar.
3.  **LoadBalancer:** Meminta Cloud Provider (AWS/GCP) untuk menyediakan Load Balancer eksternal dan memberikan IP Publik khusus.

**Mengapa menggunakan ClusterIP?**
Karena kita menggunakan **Ingress Controller (Traefik)**. Praktik terbaiknya adalah mengekspos aplikasi menggunakan Ingress (sebagai pintu tunggal HTTP/HTTPS). Ingress akan meneruskan trafik ke Service tipe **ClusterIP**. Menggunakan ClusterIP lebih aman karena aplikasi tidak terekspos langsung ke port server fisik, dan komunikasi antar microservice (BE1 <-> BE2) cukup terjadi di jaringan internal cluster.

---

## 11. Pelajaran Terpenting (Lesson Learned)

Pelajaran terpenting adalah betapa krusialnya **Konsistensi Konfigurasi (Environment Variables)** antara kode aplikasi lokal, CI/CD pipeline, dan lingkungan server (Kubernetes).

Sebagian besar error (*CrashLoopBackOff*, *Unauthorized*) terjadi bukan karena kode program yang salah, melainkan karena ketidakcocokan nama variabel (`PROD_USERNAME` vs `DATABASE_USERNAME`), ketidaksinkronan nama Database (`-dev` vs `-dev-2`), atau data user yang tidak sinkron antar microservices.

**Penerapan konsep CI/CD pada proyek lain:**
1.  Menstandarisasi penamaan variabel environment sejak awal development.
2.  Mengotomatisasi deployment untuk menghindari *human error* saat konfigurasi manual.
3.  Menggunakan *secrets management* yang baik untuk keamanan data di semua environment.