# Laporan Tugas Kelompok
http://localhost:8083/v3/api-docs

# Laporan Praktikum 9 

## 1. Bukti Deployment

Berikut dokumentasi proses deployment untuk setiap environment.

| Jenis Hasil | Gambar |
|---|---|
| **Deploy GitLab Sidating BE** | ![Deploy Gitlab Sidating BE](src/main/resources/public/Deploy-Gitlab-Sidating-BE.jpg) |
| **Deploy GitLab Sidating FE** | ![Deploy Gitlab Sidating FE](src/main/resources/public/Deploy-Gitlab-Sidating-FE.jpg) |
| **Deploy GitLab TI BE** | ![Deploy Gitlab TI BE](src/main/resources/public/Deploy-Gitlab-TI-BE.jpg) |
| **Deploy GitLab TI FE** | ![Deploy Gitlab TI FE](src/main/resources/public/Deploy-Gitlab-TI-FE.jpg) |
| **Deploy Kubernetes** | ![Deploy Kubernetes](src/main/resources/public/Deploy%20Kubernetes.jpg) |

---

Berikut dokumentasi Testing BE dan FE Sidating dan TI.

| Jenis Hasil | Gambar |
|---|---|
| **Test 1 BE 1** | ![Test 1 BE 1](src/main/resources/public/Test-1%20BE-1.jpg) |
| **Test 1 BE 2** | ![Test 1 BE 2](src/main/resources/public/Test-1%20BE-2.jpg) |
| **Test 1 BE1-BE2** | ![Test 1 BE1-BE2](src/main/resources/public/Test%201%20BE1-BE2.jpg) |
| **Test 1 FE** | ![Test 1 FE](src/main/resources/public/Test%201%20FE.jpg) |
| **Test 2 BE 1** | ![Test 2 BE 1](src/main/resources/public/Test-2%20BE-1.jpg) |
| **Test 2 BE 2** | ![Test 2 BE 2](src/main/resources/public/Test-2%20BE-2.jpg) |
| **Test 2 BE1-BE2** | ![Test 2 BE1-BE2](src/main/resources/public/Test%202%20BE1-BE2.jpg) |
| **Test TI BE** | ![Test TI BE](src/main/resources/public/Test%20TI%20BE.jpg) |
| **Test TI FE** | ![Test TI FE](src/main/resources/public/Test%20TI%20FE.jpg) |
---

## 2. Diagram Pipeline CI/CD (Saat Ini)

![Diagram CI/CD Current](src/main/resources/public/P09-1.png)

### Deskripsi Singkat

Pipeline CI/CD yang digunakan saat ini terdiri dari tiga tahap utama:

1. **Build Job**  
   - Runner menggunakan image `eclipse-temurin`.  
   - Menjalankan `./gradlew clean build -x test` untuk menghasilkan `app.jar`.  
   - Artifact seperti JAR, Dockerfile, dan file manifest Kubernetes disimpan untuk digunakan di stage berikutnya.

2. **Push Job**  
   - Menggunakan image `docker:24` dengan Docker-in-Docker.  
   - Melakukan `docker login`, `docker build`, dan `docker push` ke Docker Hub atau GitLab Container Registry.

3. **Deploy Job**  
   - Menggunakan image `alpine:latest`.  
   - Menginstall SSH, mengupload file `deployment.yaml`, `service.yaml`, `ingress.yaml`, dan secret/configmap ke EC2 melalui SCP.  
   - Menjalankan `kubectl apply -f k8s/` pada cluster k3s di EC2.  
   - Deployment dianggap berhasil jika pod baru berjalan dan tidak ada error CORS.

Pipeline ini berfungsi, namun masih minimalis dan belum mencakup pengujian, kualitas kode, serta keamanan.

---


## 3. Diagram Pipeline CI/CD (Improvement)

![Diagram CI/CD Improvement](src/main/resources/public/P09-2.png)

### Penjelasan Improvement

Pipeline CI/CD versi improvement dirancang untuk menjadi lebih lengkap, aman, dan terstruktur dibanding pipeline yang digunakan saat ini. Pada pipeline baru, proses tidak hanya terdapat tahap build, push, dan deploy saja, tetapi diperluas dengan beberapa langkah penting yang memastikan kualitas aplikasi. Setelah developer melakukan *git push*, pipeline akan menjalankan tahap build seperti biasa, namun sekarang diikuti oleh tahap *test* yang menjalankan unit test serta menghasilkan laporan code coverage. Tahap ini membantu memastikan bahwa fitur inti aplikasi tetap berfungsi dengan baik dan perubahan baru tidak merusak fungsi sebelumnya. 

Selain pengujian, pipeline ini juga diperkuat dengan tahap *code quality*. Tujuannya adalah untuk mendeteksi potensi bug, duplikasi kode, dan *code smell*, serta memastikan bahwa perubahan kode memenuhi standar kualitas melalui mekanisme *quality gate*. 

Setelah seluruh tahap kualitas terpenuhi, barulah aplikasi dibangun menjadi Docker image dan diterapkan terlebih dahulu pada lingkungan *staging*. Pada tahap ini, aplikasi memastikan bahwa build yang telah lulus pengujian benar-benar stabil. Jika semua tahap ini berhasil, barulah pipeline melakukan deployment ke production menggunakan strategi yang lebih modern yang memungkinkan perubahan dilakukan tanpa menghentikan layanan. Bila terjadi kegagalan, mekanisme auto-rollback dapat mengembalikan aplikasi ke versi sebelumnya secara otomatis. 

### **Referensi**

- GitLab CI/CD Best Practices — https://docs.gitlab.com/ee/ci/best_practices  
- Kubernetes Deployment Strategies — https://kubernetes.io/docs/concepts/workloads/controllers/deployment/  


---

## 4. Elastic IP pada EC2
AWS EC2 secara default memberikan IP Publik yang dinamis. Jika instance dimatikan (*stop*) dan dinyalakan kembali (*start*), IP Publik tersebut akan berubah. Mengaitkan **Elastic IP** memastikan instance memiliki IP statis (tetap) yang tidak berubah meskipun server di-restart.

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

* **Docker (Database):** Konfigurasi *start on restart* diterapkan menggunakan flag `restart: always` atau `restart: unless-stopped` pada command `docker run` atau file `docker-compose.yml`. Ini memastikan database otomatis nyala kembali jika server reboot.
* **Kubernetes (Aplikasi):** Di Kubernetes, konsep ini sudah **bawaan (default)** dari resource `Deployment`. Controller Kubernetes selalu memantau "Desired State". Jika kita minta 1 replica, dan server mati lalu nyala lagi, Kubelet akan otomatis menyalakan ulang Pod tersebut untuk memenuhi status yang diinginkan. Kita tidak perlu konfigurasi tambahan, itu adalah fitur native Kubernetes.

---

## 9. Keuntungan Menggunakan Kubernetes

Dibandingkan menjalankan image docker langsung di server, Kubernetes memberikan keuntungan:

* **Self-Healing:** Jika aplikasi crash (seperti error database), Kubernetes otomatis me-restart container tanpa campur tangan manusia.
* **Zero-Downtime Deployment:** Saat update aplikasi, Kubernetes melakukan *Rolling Update* (menyalakan versi baru dulu, baru mematikan versi lama), sehingga user tidak merasakan aplikasi mati.
* **Config Management:** Memudahkan pengelolaan Environment Variable (ConfigMap/Secret) secara terpusat, sehingga tidak perlu hardcode konfigurasi di dalam container.
* **Service Discovery:** Kubernetes memudahkan komunikasi antar servis (BE1 ke BE2) menggunakan nama service (DNS Internal), tidak perlu pusing memikirkan IP Address container yang berubah-ubah.

---

## 10. Tipe Service Kubernetes

Perbedaan ketiga tipe service:
1.  **ClusterIP:** Memberikan IP internal yang hanya bisa diakses dari **dalam** cluster itu sendiri.
2.  **NodePort:** Membuka port spesifik pada IP fisik server (Node) agar bisa diakses dari luar.
3.  **LoadBalancer:** Meminta Cloud Provider (AWS/GCP) untuk menyediakan Load Balancer eksternal dan memberikan IP Publik khusus.

Alasan menggunakan Cluster IP adalah karena kita menggunakan **Ingress Controller (Traefik)**. Praktik terbaiknya adalah mengekspos aplikasi menggunakan Ingress (sebagai pintu tunggal HTTP/HTTPS). Ingress akan meneruskan trafik ke Service tipe **ClusterIP**. Menggunakan ClusterIP lebih aman karena aplikasi tidak terekspos langsung ke port server fisik, dan komunikasi antar microservice (BE1 <-> BE2) cukup terjadi di jaringan internal cluster.

---

## 11. Pelajaran Terpenting (Lesson Learned)

Pelajaran terpenting adalah betapa pentingnya  **Konsistensi Konfigurasi (Environment Variables)** antara kode aplikasi lokal, CI/CD pipeline, dan lingkungan server (Kubernetes).

Sebagian besar error (*CrashLoopBackOff*, *Unauthorized*) terjadi bukan karena kode program yang salah, melainkan karena ketidakcocokan nama variabel (`PROD_USERNAME` vs `DATABASE_USERNAME`), ketidaksinkronan nama Database (`-dev` vs `-dev-2`), atau data user yang tidak sinkron antar microservices.

**Penerapan konsep CI/CD pada proyek lain:**
1.  Menstandarisasi penamaan variabel environment sejak awal development.
2.  Mengotomatisasi deployment untuk menghindari *human error* saat konfigurasi manual.
3.  Menggunakan *secrets management* yang baik untuk keamanan data di semua environment.