package ui;

import java.awt.AlphaComposite;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.Icon;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;

import connect.PhienDangNhap;
import dao.CaLamViec_DAO;
import dao.TaiKhoan_DAO;
import entity.CaLamViec;
import service.BaoCaoService;

public class UI_TrangChu extends JFrame implements ActionListener {
    private Color bgMain = new Color(245, 247, 250);      
    private Color bgWhite = Color.WHITE;                  
    private Color textDark = new Color(30, 30, 30);       
    private Color textGray = new Color(130, 130, 130);    
    private Color colorBlue = new Color(37, 99, 235);     
    private Color bgHover = new Color(239, 246, 255);     

    private MenuButton btnTongQuan, btnSanPham, btnKhachHang, btnBanHang, btnKhuyenMai, btnNhanVien, btnHoaDon, btnBaoHanh, btnBaoCao;
    
    private JPanel pnlCards; 
    private CardLayout cardLayout;
    private JPanel pnlBreadcrumb;
    private JLabel lblPageTitle; 
    
    private PNL_TrangChu pnlTrangChu;
    private PNL_KhachHang uiKhachHang;
    private final CaLamViec_DAO caLamViecDAO = new CaLamViec_DAO();
    private JLabel lblTrangThaiCa;
    private JButton btnCaLamViec;
    private String currentCardName = "TongQuan";

    class HiDPIIcon implements Icon {
        private Image image;
        private int width, height;

        public HiDPIIcon(Image image, int width, int height) {
            this.image = image;
            this.width = width;
            this.height = height;
        }

        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            java.awt.image.BufferedImage tinted = new java.awt.image.BufferedImage(width, height, java.awt.image.BufferedImage.TYPE_INT_ARGB);
            Graphics2D tg = tinted.createGraphics();
            tg.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            tg.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            
            tg.drawImage(image, 0, 0, width, height, null);
            tg.setComposite(AlphaComposite.SrcAtop);
            tg.setColor(c.getForeground());
            tg.fillRect(0, 0, width, height);
            tg.dispose();

            g2.drawImage(tinted, x, y, null);
            g2.dispose();
        }

        @Override
        public int getIconWidth() { return width; }
        @Override
        public int getIconHeight() { return height; }
    }

    class MenuButton extends JButton {
        public boolean isActive = false; 

        public MenuButton(String text, String iconPath) {
            super(text); 
            try {
                java.net.URL imgURL = getClass().getResource(iconPath);
                if (imgURL != null) {
                    Image originalImage = new ImageIcon(imgURL).getImage();
                    setIcon(new HiDPIIcon(originalImage, 20, 20));
                }
            } catch (Exception e) {}
            
            setFont(new Font("Segoe UI", Font.BOLD, 14));
            setForeground(textGray);
            setBackground(bgWhite);
            setFocusPainted(false);
            setRolloverEnabled(false);
            setContentAreaFilled(false); 
            setBorderPainted(false);
            setCursor(new Cursor(Cursor.HAND_CURSOR));
            setHorizontalAlignment(SwingConstants.LEFT);
            setBorder(new EmptyBorder(10, 20, 10, 10));
            setIconTextGap(15);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(getBackground());
            g2.fillRoundRect(10, 0, getWidth() - 20, getHeight(), 10, 10);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    public UI_TrangChu() {
        setTitle("Hệ Thống Quản Lý - Gia Thành");
        setSize(1300, 680); 
        setResizable(true);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLayout(new BorderLayout());

        // 1. SIDEBAR
        JPanel pnlSidebar = new JPanel(new BorderLayout());
        pnlSidebar.setBackground(bgWhite);
        pnlSidebar.setPreferredSize(new Dimension(200, 0)); 
        pnlSidebar.setBorder(new MatteBorder(0, 0, 0, 1, new Color(230, 230, 230))); 

        JPanel pnlLogo = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 20));
        pnlLogo.setBackground(bgWhite);
        pnlLogo.setBorder(new EmptyBorder(0, 20, 0, 0));
        
        JLabel lblLogoIcon = new JLabel(); 
        try {
            java.net.URL logoURL = getClass().getResource("/icon/ic_logo.png"); 
            if (logoURL != null) {
                Image imgLogo = new ImageIcon(logoURL).getImage();
                Image scaledLogo = imgLogo.getScaledInstance(35, 35, Image.SCALE_SMOOTH);
                lblLogoIcon.setIcon(new ImageIcon(scaledLogo));
            }
        } catch (Exception e) {}

        JLabel lblLogoTitle = new JLabel("GIA THÀNH");
        lblLogoTitle.setFont(new Font("Segoe UI", Font.BOLD, 18));
        lblLogoTitle.setForeground(colorBlue);
        
        pnlLogo.add(lblLogoIcon);
        pnlLogo.add(lblLogoTitle);
        pnlSidebar.add(pnlLogo, BorderLayout.NORTH);

        JPanel pnlMenuWrap = new JPanel(new BorderLayout());
        pnlMenuWrap.setBackground(bgWhite);
        pnlMenuWrap.setBorder(new EmptyBorder(15, 0, 0, 0)); 

        JPanel pnlMenuTop = new JPanel(new BorderLayout(0, 5)); 
        pnlMenuTop.setBackground(bgWhite);
        
        JLabel lblCategory = new JLabel("   QUẢN LÝ KINH DOANH");
        lblCategory.setFont(new Font("Segoe UI", Font.BOLD, 10));
        lblCategory.setForeground(new Color(180, 180, 180));
        pnlMenuTop.add(lblCategory, BorderLayout.NORTH);

        JPanel pnlMenu = new JPanel(new GridLayout(0, 1, 0, 2)); 
        pnlMenu.setBackground(bgWhite);

        btnTongQuan = new MenuButton("Tổng quan", "/icon/ic_tongquan.png");
        btnSanPham = new MenuButton("Sản phẩm", "/icon/ic_sanpham.png");
        btnKhachHang = new MenuButton("Khách hàng", "/icon/ic_khachhang.png");
        btnBanHang = new MenuButton("Bán hàng", "/icon/ic_banhang.png");
        btnKhuyenMai = new MenuButton("Khuyến mãi", "/icon/ic_khuyenmai.png");
        btnNhanVien = new MenuButton("Nhân viên", "/icon/ic_nhanvien.png");
        btnHoaDon = new MenuButton("Hóa đơn", "/icon/ic_hoadon.png");
        btnBaoHanh = new MenuButton("Bảo hành", "/icon/ic_baohanh.png");
        btnBaoCao = new MenuButton("Báo cáo", "/icon/ic_baocao.png");
        
        btnTongQuan.isActive = true;
        btnTongQuan.setForeground(colorBlue);
        btnTongQuan.setBackground(bgHover);

        // Phân quyền hiển thị Sidebar theo 3 vai trò (Quản lý & Bán hàng đều có Bán hàng)
        pnlMenu.add(btnTongQuan);
        pnlMenu.add(btnSanPham);
        pnlMenu.add(btnKhachHang);
        if (PhienDangNhap.isQuanLy() || PhienDangNhap.isBanHang()) {
            pnlMenu.add(btnBanHang);
        }
        pnlMenu.add(btnKhuyenMai);
        if (PhienDangNhap.isQuanLy()) {
            pnlMenu.add(btnNhanVien);
        }
        pnlMenu.add(btnHoaDon);
        if (PhienDangNhap.isQuanLy() || PhienDangNhap.isCSKH()) {
            pnlMenu.add(btnBaoHanh);
        }
        if (PhienDangNhap.isQuanLy() || PhienDangNhap.isBanHang()) {
            pnlMenu.add(btnBaoCao);
        }
        
        pnlMenuTop.add(pnlMenu, BorderLayout.CENTER);
        pnlMenuWrap.add(pnlMenuTop, BorderLayout.NORTH); 
        pnlSidebar.add(pnlMenuWrap, BorderLayout.CENTER);

        add(pnlSidebar, BorderLayout.WEST);

        // 2. MAIN AREA
        JPanel pnlMainArea = new JPanel(new BorderLayout());
        pnlMainArea.setBackground(bgMain);

        JPanel pnlTopBar = new JPanel(new BorderLayout());
        pnlTopBar.setBackground(bgWhite);
        pnlTopBar.setPreferredSize(new Dimension(0, 85)); 
        pnlTopBar.setBorder(new MatteBorder(0, 0, 1, 0, new Color(230, 230, 230)));
        
        JPanel pnlTopLeft = new JPanel(new BorderLayout(0, 2));
        pnlTopLeft.setBackground(bgWhite);
        pnlTopLeft.setBorder(new EmptyBorder(15, 25, 10, 10)); 
        
        pnlBreadcrumb = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        pnlBreadcrumb.setBackground(bgWhite);
        
        lblPageTitle = new JLabel("Tổng quan hệ thống");
        lblPageTitle.setFont(new Font("Segoe UI", Font.BOLD, 22));
        lblPageTitle.setForeground(textDark);
        
        pnlTopLeft.add(pnlBreadcrumb, BorderLayout.NORTH);
        pnlTopLeft.add(lblPageTitle, BorderLayout.CENTER);
        pnlTopBar.add(pnlTopLeft, BorderLayout.WEST);
        
        JPanel pnlUserInfo = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 25));
        pnlUserInfo.setBackground(bgWhite);
        pnlUserInfo.setBorder(new EmptyBorder(0, 0, 0, 30));
        
        JLabel lblBell = new JLabel();
        lblBell.setCursor(new Cursor(Cursor.HAND_CURSOR)); 
        try {
            java.net.URL bellURL = getClass().getResource("/icon/ic_thongbao.png"); 
            if (bellURL != null) {
                Image imgBell = new ImageIcon(bellURL).getImage();
                Image scaledBell = imgBell.getScaledInstance(22, 22, Image.SCALE_SMOOTH);
                lblBell.setIcon(new ImageIcon(scaledBell));
            } 
        } catch (Exception e) {}
        
        JLabel lblAvatar = new JLabel(PhienDangNhap.getChuVietTat(), SwingConstants.CENTER) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(getBackground());
                g2.fillOval(0, 0, getWidth(), getHeight());
                g2.dispose();
                super.paintComponent(g); 
            }
        };
        lblAvatar.setPreferredSize(new Dimension(35, 35));
        lblAvatar.setOpaque(false); 
        lblAvatar.setBackground(bgHover);
        lblAvatar.setForeground(colorBlue);
        lblAvatar.setFont(new Font("Segoe UI", Font.BOLD, 14));
        
        JPanel pnlNameRole = new JPanel(new GridLayout(2, 1));
        pnlNameRole.setBackground(bgWhite);
        JLabel lblName = new JLabel(PhienDangNhap.getHoTen());
        lblName.setFont(new Font("Segoe UI", Font.BOLD, 13));
        JLabel lblRole = new JLabel(PhienDangNhap.getChucVu() + " (" + PhienDangNhap.getMaNV() + ")");
        lblRole.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        lblRole.setForeground(textGray);
        pnlNameRole.add(lblName);
        pnlNameRole.add(lblRole);

        JButton btnDoiMK = new JButton("Đổi mật khẩu");
        btnDoiMK.setUI(new javax.swing.plaf.basic.BasicButtonUI());
        btnDoiMK.setOpaque(true);
        btnDoiMK.setRolloverEnabled(false);
        btnDoiMK.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        btnDoiMK.setBackground(Color.WHITE);
        btnDoiMK.setForeground(textDark);
        btnDoiMK.setFocusPainted(false);
        btnDoiMK.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnDoiMK.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(210, 214, 220)),
                new EmptyBorder(5, 10, 5, 10)));
        btnDoiMK.addActionListener(e -> moDialogDoiMatKhau());

        JButton btnDangXuat = new JButton("Đăng xuất");
        btnDangXuat.setUI(new javax.swing.plaf.basic.BasicButtonUI());
        btnDangXuat.setOpaque(true);
        btnDangXuat.setRolloverEnabled(false);
        btnDangXuat.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btnDangXuat.setBackground(new Color(254, 226, 226));
        btnDangXuat.setForeground(new Color(220, 38, 38));
        btnDangXuat.setFocusPainted(false);
        btnDangXuat.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnDangXuat.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(252, 165, 165)),
                new EmptyBorder(5, 10, 5, 10)));
        btnDangXuat.addActionListener(e -> {
            if (PhienDangNhap.isQuanLy() || PhienDangNhap.isBanHang()) {
                CaLamViec caDangMo = caLamViecDAO.layCaDangMo();
                if (caDangMo != null) {
                    int choice = JOptionPane.showConfirmDialog(this,
                            "Hiện ca làm việc [" + caDangMo.getMaCa() + "] vẫn đang mở.\n"
                                    + "Bạn có muốn kết ca trước khi đăng xuất không?",
                            "Nhắc nhở kết ca", JOptionPane.YES_NO_CANCEL_OPTION, JOptionPane.QUESTION_MESSAGE);
                    if (choice == JOptionPane.CANCEL_OPTION || choice == JOptionPane.CLOSED_OPTION) {
                        return;
                    }
                    if (choice == JOptionPane.YES_OPTION) {
                        boolean daDong = DialogCaLamViec.moDialogKetCa(this, caLamViecDAO, caDangMo);
                        capNhatTrangThaiCa();
                        if (!daDong) return;
                    }
                    PhienDangNhap.dangXuat();
                    this.dispose();
                    new UI_DangNhap().setVisible(true);
                    return;
                }
            }
            int confirm = JOptionPane.showConfirmDialog(this, "Bạn có chắc muốn đăng xuất khỏi hệ thống?",
                    "Xác nhận đăng xuất", JOptionPane.YES_NO_OPTION);
            if (confirm == JOptionPane.YES_OPTION) {
                PhienDangNhap.dangXuat();
                this.dispose();
                new UI_DangNhap().setVisible(true);
            }
        });

        if (PhienDangNhap.isQuanLy() || PhienDangNhap.isBanHang()) {
            lblTrangThaiCa = new JLabel();
            lblTrangThaiCa.setFont(new Font("Segoe UI", Font.BOLD, 11));
            lblTrangThaiCa.setOpaque(true);
            lblTrangThaiCa.setBorder(new EmptyBorder(5, 10, 5, 10));

            btnCaLamViec = new JButton();
            btnCaLamViec.setUI(new javax.swing.plaf.basic.BasicButtonUI());
            btnCaLamViec.setFont(new Font("Segoe UI", Font.BOLD, 12));
            btnCaLamViec.setFocusPainted(false);
            btnCaLamViec.setRolloverEnabled(false);
            btnCaLamViec.setOpaque(true);
            btnCaLamViec.setCursor(new Cursor(Cursor.HAND_CURSOR));
            btnCaLamViec.addActionListener(e -> xuLyNutCaLamViec());

            capNhatTrangThaiCa();

            pnlUserInfo.add(lblTrangThaiCa);
            pnlUserInfo.add(btnCaLamViec);
            pnlUserInfo.add(Box.createHorizontalStrut(6));
        }

        pnlUserInfo.add(lblBell);
        pnlUserInfo.add(Box.createHorizontalStrut(8));
        pnlUserInfo.add(lblAvatar);
        pnlUserInfo.add(pnlNameRole);
        pnlUserInfo.add(Box.createHorizontalStrut(10));
        pnlUserInfo.add(btnDoiMK);
        pnlUserInfo.add(btnDangXuat);
        pnlTopBar.add(pnlUserInfo, BorderLayout.EAST);
        pnlMainArea.add(pnlTopBar, BorderLayout.NORTH);

        cardLayout = new CardLayout();
        pnlCards = new JPanel(cardLayout);
        pnlCards.setBackground(bgMain);
        
        uiKhachHang = new PNL_KhachHang();
        // =========================================================
        // KẾT NỐI SỰ KIỆN TỪ BÁN HÀNG QUA TRANG CHỦ
        // =========================================================
        Runnable veDanhSachHoaDon = () -> {
            setActiveMenu(btnHoaDon);
            chuyenTrang(new String[][]{{"Hóa đơn", "HoaDon", "Quản lý hóa đơn"}});
        };
        
        // 1. Hành động khi bấm "Thanh toán"
        Runnable actionThanhToan = () -> {
            setActiveMenu(btnHoaDon); // Đổi Sidebar sang Tab Hóa Đơn
            chuyenTrang(new String[][]{{"Hóa đơn", "HoaDon", "Quản lý hóa đơn"}, {"Lập hóa đơn", "LapHoaDon", "Lập hóa đơn bán hàng"}});
        };
        
        // 2. Hành động khi bấm "Đăng ký khách hàng mới"
        Runnable actionThemKhach = () -> {
            setActiveMenu(btnKhachHang); 
            uiKhachHang.moFormDangKy(); // Ép màn hình Khách hàng mở sẵn Form Thêm mới
            chuyenTrang(new String[][]{{"Khách hàng", "KhachHang", "Đăng ký khách hàng mới"}});
        };
        
//        PNL_ChiTietHoaDon chiTietHoaDon = new PNL_ChiTietHoaDon(veDanhSachHoaDon);
        
        pnlTrangChu = new PNL_TrangChu();
        pnlCards.add(pnlTrangChu, "TongQuan"); 

        pnlCards.add(new PNL_SanPham(), "SanPham"); 
        pnlCards.add(uiKhachHang, "KhachHang");        
        pnlCards.add(new PNL_BanHang(actionThanhToan, actionThemKhach), "BanHang");
        
        pnlCards.add(new PNL_KhuyenMai(), "KhuyenMai");
        pnlCards.add(new PNL_NhanVien(), "NhanVien");
        pnlCards.add(new PNL_HoaDon(), "HoaDon");
//        pnlCards.add(new PNL_LapHoaDon(veDanhSachHoaDon), "LapHoaDon");
//        pnlCards.add(chiTietHoaDon, "ChiTietHoaDon");
//        pnlCards.add(new PNL_HoaDon(
//            () -> {
//                setActiveMenu(btnHoaDon);
//                chuyenTrang(new String[][]{{"Hóa đơn", "HoaDon", "Quản lý hóa đơn"}, {"Lập hóa đơn", "LapHoaDon", "Lập hóa đơn bán hàng"}});
//            },
//            hoaDon -> {
//                chiTietHoaDon.setHoaDon(hoaDon);
//                setActiveMenu(btnHoaDon);
//                chuyenTrang(new String[][]{{"Hóa đơn", "HoaDon", "Quản lý hóa đơn"}, {"Chi tiết hóa đơn", "ChiTietHoaDon", "Chi tiết hóa đơn"}});
//            }), "HoaDon");
        pnlCards.add(new PNL_BaoHanh(), "BaoHanh");
        if (PhienDangNhap.isQuanLy() || PhienDangNhap.isBanHang()) {
            pnlCards.add(new PNL_BaoCao(new BaoCaoService.Access(PhienDangNhap.getMaNV(), PhienDangNhap.isQuanLy())), "BaoCao");
        }
        
        
        btnTongQuan.addActionListener(this);
        btnSanPham.addActionListener(this);
        btnKhachHang.addActionListener(this);
        btnBanHang.addActionListener(this);     
        btnKhuyenMai.addActionListener(this);
        btnNhanVien.addActionListener(this);
        btnHoaDon.addActionListener(this);
        btnBaoHanh.addActionListener(this);
        btnBaoCao.addActionListener(this);
        
        pnlMainArea.add(pnlCards, BorderLayout.CENTER);
        add(pnlMainArea, BorderLayout.CENTER);
        
        chuyenTrang(new String[][]{{"Tổng quan", "TongQuan", "Tổng quan hệ thống"}});

        // Nhắc mở ca ngay sau khi đăng nhập nếu chưa có ca đang mở (Quản lý / Bán hàng)
        if (PhienDangNhap.isQuanLy() || PhienDangNhap.isBanHang()) {
            SwingUtilities.invokeLater(() -> {
                if (caLamViecDAO.layCaDangMo() == null) {
                    int choice = JOptionPane.showConfirmDialog(this,
                            "Hiện chưa có ca làm việc nào đang mở.\n"
                                    + "Bạn cần mở ca và nhập tiền quỹ đầu ca để có thể bán hàng và thống kê ca hiện tại.\n\n"
                                    + "Bạn có muốn mở ca ngay bây giờ không?",
                            "Nhắc nhở mở ca làm việc",
                            JOptionPane.YES_NO_OPTION,
                            JOptionPane.INFORMATION_MESSAGE);
                    if (choice == JOptionPane.YES_OPTION) {
                        DialogCaLamViec.moDialogMoCa(this, caLamViecDAO);
                        capNhatTrangThaiCa();
                    }
                }
            });
        }
    }

    private void capNhatTrangThaiCa() {
        if (lblTrangThaiCa == null || btnCaLamViec == null) return;
        CaLamViec ca = caLamViecDAO.layCaDangMo();
        if (ca != null) {
            lblTrangThaiCa.setText("● Ca: " + ca.getMaCa());
            lblTrangThaiCa.setBackground(new Color(236, 253, 245));
            lblTrangThaiCa.setForeground(new Color(22, 163, 74));
            lblTrangThaiCa.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(new Color(167, 243, 208)),
                    new EmptyBorder(4, 9, 4, 9)));

            btnCaLamViec.setText("🔒 Kết ca");
            btnCaLamViec.setBackground(new Color(254, 243, 199));
            btnCaLamViec.setForeground(new Color(180, 83, 9));
            btnCaLamViec.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(new Color(252, 211, 77)),
                    new EmptyBorder(5, 10, 5, 10)));
            btnCaLamViec.setToolTipText("Kiểm kê két tiền và đóng ca làm việc hiện tại");
        } else {
            lblTrangThaiCa.setText("● Chưa mở ca");
            lblTrangThaiCa.setBackground(new Color(254, 242, 242));
            lblTrangThaiCa.setForeground(new Color(220, 38, 38));
            lblTrangThaiCa.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(new Color(254, 202, 202)),
                    new EmptyBorder(4, 9, 4, 9)));

            btnCaLamViec.setText("▶ Mở ca");
            btnCaLamViec.setBackground(new Color(22, 163, 74));
            btnCaLamViec.setForeground(Color.WHITE);
            btnCaLamViec.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(new Color(22, 163, 74)),
                    new EmptyBorder(5, 11, 5, 11)));
            btnCaLamViec.setToolTipText("Mở ca làm việc mới và nhập số tiền quỹ đầu ca");
        }
    }

    private void xuLyNutCaLamViec() {
        CaLamViec ca = caLamViecDAO.layCaDangMo();
        if (ca == null) {
            DialogCaLamViec.moDialogMoCa(this, caLamViecDAO);
            capNhatTrangThaiCa();
        } else {
            boolean daDong = DialogCaLamViec.moDialogKetCa(this, caLamViecDAO, ca);
            capNhatTrangThaiCa();
            if (daDong && "BanHang".equals(currentCardName)) {
                setActiveMenu(btnTongQuan);
                chuyenTrang(new String[][]{{"Tổng quan", "TongQuan", "Tổng quan hệ thống"}});
            }
        }
    }

    private JPanel createTongQuanPanel() {
        JPanel pnlContent = new JPanel(new BorderLayout());
        pnlContent.setBackground(bgMain);
        JLabel lblHint = new JLabel("Màn hình Tổng quan đang trống. Hãy bấm menu Sản phẩm bên trái!");
        lblHint.setHorizontalAlignment(SwingConstants.CENTER);
        lblHint.setForeground(Color.GRAY);
        pnlContent.add(lblHint, BorderLayout.CENTER);
        return pnlContent;
    }
    
    // --- HÀM MỚI: Dùng để đồng bộ màu nút Sidebar ---
    private void setActiveMenu(MenuButton clickedBtn) {
        MenuButton[] btns = {btnTongQuan, btnSanPham, btnKhachHang, btnBanHang, btnKhuyenMai, btnNhanVien, btnHoaDon, btnBaoHanh, btnBaoCao};
        for(MenuButton btn : btns) {
            if(btn != null) {
                btn.isActive = false;
                btn.setBackground(bgWhite);
                btn.setForeground(textGray);
            }
        }
        if (clickedBtn != null) {
            clickedBtn.isActive = true;
            clickedBtn.setBackground(bgHover);
            clickedBtn.setForeground(colorBlue);
        }
    }
    
    public void chuyenTrang(String[][] path) {
        pnlBreadcrumb.removeAll(); 
        
        for (int i = 0; i < path.length; i++) {
            String tenTrang = path[i][0];
            String tenCard = path[i][1];
            String tieuDeChinh = path[i][2]; 
            
            JLabel lbl = new JLabel(tenTrang);
            if (i == path.length - 1) { 
                lbl.setFont(new Font("Segoe UI", Font.PLAIN, 13));
                lbl.setForeground(textGray);
                pnlBreadcrumb.add(lbl);
                
                lblPageTitle.setText(tieuDeChinh);
            } else { 
                lbl.setFont(new Font("Segoe UI", Font.PLAIN, 13));
                lbl.setForeground(colorBlue);
                lbl.setCursor(new Cursor(Cursor.HAND_CURSOR));
                
                final int index = i;
                lbl.addMouseListener(new MouseAdapter() {
                    public void mouseClicked(MouseEvent e) {
                        String[][] newPath = new String[index + 1][3];
                        for (int j = 0; j <= index; j++) {
                            newPath[j] = path[j];
                        }
                        chuyenTrang(newPath);
                    }
                });
                pnlBreadcrumb.add(lbl);
                
                JLabel lblSeparator = new JLabel(" > ");
                lblSeparator.setFont(new Font("Segoe UI", Font.PLAIN, 13));
                lblSeparator.setForeground(textGray);
                pnlBreadcrumb.add(lblSeparator);
            }
        }
        
        currentCardName = path[path.length - 1][1];
        cardLayout.show(pnlCards, currentCardName);
        pnlBreadcrumb.revalidate();
        pnlBreadcrumb.repaint();
        pnlCards.revalidate();
        pnlCards.repaint();
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        Object source = e.getSource();
        
        if (source == btnTongQuan) {
            setActiveMenu(btnTongQuan);
            if (pnlTrangChu != null) pnlTrangChu.refreshData();
            chuyenTrang(new String[][]{{"Tổng quan", "TongQuan", "Tổng quan hệ thống"}});
        } else if (source == btnSanPham) {
            setActiveMenu(btnSanPham);
            chuyenTrang(new String[][]{{"Sản phẩm", "SanPham", PhienDangNhap.isQuanLy() ? "Quản lý sản phẩm" : "Tra cứu sản phẩm"}});
        } else if (source == btnKhachHang) {
            setActiveMenu(btnKhachHang);
            uiKhachHang.moDanhSach(); 
            chuyenTrang(new String[][]{{"Khách hàng", "KhachHang", "Quản lý khách hàng"}});
        } else if (source == btnBanHang) {
            if (!PhienDangNhap.isQuanLy() && !PhienDangNhap.isBanHang()) {
                JOptionPane.showMessageDialog(this, "Chỉ Quản lý và nhân viên Bán hàng mới có quyền truy cập chức năng này!", "Không có quyền", JOptionPane.WARNING_MESSAGE);
                return;
            }
            if (caLamViecDAO.layCaDangMo() == null) {
                int choice = JOptionPane.showConfirmDialog(this,
                        "Chưa có ca làm việc đang mở nên không thể bán hàng!\n"
                                + "Bạn có muốn mở ca làm việc ngay bây giờ không?",
                        "Yêu cầu mở ca", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
                if (choice == JOptionPane.YES_OPTION) {
                    CaLamViec opened = DialogCaLamViec.moDialogMoCa(this, caLamViecDAO);
                    capNhatTrangThaiCa();
                    if (opened == null) return;
                } else {
                    return;
                }
            }
            setActiveMenu(btnBanHang);
            chuyenTrang(new String[][]{{"Bán hàng", "BanHang", "Quản lý bán hàng tại quầy"}});
        } else if (source == btnKhuyenMai) {
            setActiveMenu(btnKhuyenMai);
            chuyenTrang(new String[][]{{"Khuyến mãi", "KhuyenMai", "Chương trình khuyến mãi"}});
        } else if (source == btnNhanVien) {
            if (!PhienDangNhap.isQuanLy()) {
                JOptionPane.showMessageDialog(this, "Chỉ Quản lý mới có quyền quản lý nhân sự!", "Không có quyền", JOptionPane.WARNING_MESSAGE);
                return;
            }
            setActiveMenu(btnNhanVien);
            chuyenTrang(new String[][]{{"Nhân viên", "NhanVien", "Quản lý nhân sự"}});
        } else if (source == btnHoaDon) {
            setActiveMenu(btnHoaDon);
            chuyenTrang(new String[][]{{"Hóa đơn", "HoaDon", "Quản lý hóa đơn"}});
        } else if (source == btnBaoHanh) {
            if (!PhienDangNhap.isQuanLy() && !PhienDangNhap.isCSKH()) {
                JOptionPane.showMessageDialog(this, "Bạn không có quyền truy cập chức năng Bảo hành!", "Không có quyền", JOptionPane.WARNING_MESSAGE);
                return;
            }
            setActiveMenu(btnBaoHanh);
            chuyenTrang(new String[][]{{"Bảo hành", "BaoHanh", "Tiếp nhận bảo hành & Sửa chữa"}});
        } else if (source == btnBaoCao) {
            if (!PhienDangNhap.isQuanLy() && !PhienDangNhap.isBanHang()) {
                JOptionPane.showMessageDialog(this, "Bạn không có quyền truy cập chức năng Báo cáo!", "Không có quyền", JOptionPane.WARNING_MESSAGE);
                return;
            }
            setActiveMenu(btnBaoCao);
            chuyenTrang(new String[][]{{"Báo cáo", "BaoCao", "Thống kê doanh thu & Báo cáo"}});
        }
    }

    private void moDialogDoiMatKhau() {
        JPasswordField txtCu = new JPasswordField();
        JPasswordField txtMoi = new JPasswordField();
        JPasswordField txtXacNhan = new JPasswordField();
        JPanel p = new JPanel(new GridLayout(0, 1, 0, 6));
        p.add(new JLabel("Mật khẩu hiện tại:"));
        p.add(txtCu);
        p.add(new JLabel("Mật khẩu mới (ít nhất 6 ký tự):"));
        p.add(txtMoi);
        p.add(new JLabel("Nhập lại mật khẩu mới:"));
        p.add(txtXacNhan);

        int res = JOptionPane.showConfirmDialog(this, p, "Đổi mật khẩu (" + PhienDangNhap.getMaNV() + ")",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (res != JOptionPane.OK_OPTION) return;

        String cu = new String(txtCu.getPassword());
        String moi = new String(txtMoi.getPassword());
        String xn = new String(txtXacNhan.getPassword());
        if (!moi.equals(xn)) {
            JOptionPane.showMessageDialog(this, "Mật khẩu xác nhận không khớp!", "Lỗi", JOptionPane.ERROR_MESSAGE);
            return;
        }
        String loi = new TaiKhoan_DAO().doiMatKhau(PhienDangNhap.getMaNV(), cu, moi);
        if (loi != null) {
            JOptionPane.showMessageDialog(this, loi, "Lỗi", JOptionPane.ERROR_MESSAGE);
        } else {
            JOptionPane.showMessageDialog(this, "Đổi mật khẩu thành công!", "Thành công", JOptionPane.INFORMATION_MESSAGE);
        }
    }

    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception e) {}
        SwingUtilities.invokeLater(() -> new UI_TrangChu().setVisible(true));
    }
}