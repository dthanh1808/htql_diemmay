package ui;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.ComponentOrientation;
import java.awt.Cursor;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Image;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Window;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.MouseEvent;
import java.awt.event.MouseListener;
import java.awt.event.MouseMotionAdapter;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import javax.swing.BorderFactory;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableCellRenderer;

import com.toedter.calendar.JDateChooser;

import connect.ConnectDB;
import connect.PhienDangNhap;
import dao.KhuyenMai_DAO;
import dao.SanPhamDAO;
import entity.DanhMuc;
import entity.KhuyenMai;
import entity.SanPham;

public class PNL_KhuyenMai extends JPanel implements ActionListener, MouseListener {

	private static final long serialVersionUID = 1L;

	// Chế độ của form
	private static final int MODE_THEM = 0;
	private static final int MODE_SUA = 1;
	private static final int MODE_XEM = 2;

	private static final int COT_THAO_TAC = 7;
	private static final int PAGE_SIZE = 10;

	private static final String[] LOAI_KM = { KhuyenMai.LOAI_PHAN_TRAM, KhuyenMai.LOAI_TIEN_MAT,
			KhuyenMai.LOAI_TANG_SP };
	private static final String[] TRANG_THAI_KM = { KhuyenMai.TT_CHO, KhuyenMai.TT_DANG, KhuyenMai.TT_KET_THUC,
			KhuyenMai.TT_HUY };

	private JTable table;
	private DefaultTableModel model;

	private JTextField txtSearch, txtFromDate, txtToDate;
	private JComboBox<String> cbStatus, cbType, cbValue;
	private JButton btnAdd, btnClearFilter;
	private JLabel lblTableTitle, lblInfo;
	private JPanel pnlPages;

	private final KhuyenMai_DAO km_dao = new KhuyenMai_DAO();
	private final SanPhamDAO sp_dao = new SanPhamDAO();

	private List<KhuyenMai> dsAll = new ArrayList<>();
	private List<KhuyenMai> dsHienThi = new ArrayList<>();

	private int trangHienTai = 1;
	private int viTriBatDau = 0;

	private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy");

	private static final DateTimeFormatter DATE_PARSE = DateTimeFormatter.ofPattern("dd/MM/uuuu")
			.withResolverStyle(ResolverStyle.STRICT);

	private Color bgMain = new Color(245, 247, 250);
	private Color bgWhite = Color.WHITE;
	private Color textDark = new Color(30, 30, 30);
	private Color textGray = new Color(130, 130, 130);
	private Color colorBlue = new Color(37, 99, 235);
	private Color bgHover = new Color(239, 246, 255);

	// ==========================================
	// PANEL BO TRÒN
	// ==========================================

	class RoundedPanel extends JPanel {

		private static final long serialVersionUID = 1L;
		private int cornerRadius;

		public RoundedPanel(int radius, Color bgColor) {
			this.cornerRadius = radius;
			setBackground(bgColor);
			setOpaque(false);
		}

		@Override
		protected void paintComponent(Graphics g) {
			Graphics2D g2 = (Graphics2D) g.create();
			g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			g2.setColor(getBackground());
			g2.fillRoundRect(0, 0, getWidth(), getHeight(), cornerRadius, cornerRadius);
			g2.dispose();
			super.paintComponent(g);
		}
	}

	// ==========================================
	// RENDERER ICON XEM / SỬA / TÙY CHỌN
	// ==========================================

	class ActionRenderer extends JPanel implements TableCellRenderer {

		private static final long serialVersionUID = 1L;
		private JLabel lblView = new JLabel();
		private JLabel lblEdit = new JLabel();
		private JLabel lblMore = new JLabel();

		public ActionRenderer() {
			setLayout(new FlowLayout(FlowLayout.CENTER, 6, 8));
			setOpaque(true);

			napIcon(lblView, "/icon/ic_xemchitiet.png", "Xem");
			napIcon(lblEdit, "/icon/ic_chinhsua.png", "Sửa");
			lblMore.setText("...");
			lblMore.setFont(new Font("Segoe UI", Font.BOLD, 13));
			lblMore.setForeground(textDark);

			add(lblView);
			add(lblEdit);
			add(lblMore);
		}

		private void napIcon(JLabel lbl, String path, String textDuPhong) {
			try {
				java.net.URL url = getClass().getResource(path);
				if (url != null) {
					Image img = new ImageIcon(url).getImage().getScaledInstance(16, 16, Image.SCALE_SMOOTH);
					lbl.setIcon(new ImageIcon(img));
				} else {
					lbl.setText(textDuPhong);
				}
			} catch (Exception e) {
				lbl.setText(textDuPhong);
			}
		}

		@Override
		public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus,
				int row, int column) {
			setBackground(isSelected ? table.getSelectionBackground() : table.getBackground());
			return this;
		}
	}

	// ==========================================
	// CONSTRUCTOR
	// ==========================================

	public PNL_KhuyenMai() {
		setLayout(new BorderLayout(0, 15));
		setBackground(bgMain);
		setBorder(new EmptyBorder(15, 20, 15, 20));

		// ==========================================
		// 1. THANH TÌM KIẾM VÀ LỌC
		// ==========================================

		RoundedPanel pnlFilter = new RoundedPanel(12, bgWhite);
		pnlFilter.setLayout(new BorderLayout(0, 10));
		pnlFilter.setBorder(new EmptyBorder(15, 15, 15, 15));

		JPanel pnlFilterTop = new JPanel(new GridBagLayout());
		pnlFilterTop.setOpaque(false);
		pnlFilterTop.setBorder(new EmptyBorder(0, 0, 5, 0));
		pnlFilterTop.setMinimumSize(new Dimension(0, 60));
		pnlFilterTop.setPreferredSize(new Dimension(0, 60));

		GridBagConstraints gbcTop = new GridBagConstraints();
		gbcTop.fill = GridBagConstraints.BOTH;
		gbcTop.anchor = GridBagConstraints.NORTH;
		gbcTop.insets = new Insets(0, 0, 0, 12);
		gbcTop.weighty = 1.0;

		// Ô tìm kiếm

		JPanel pnlSearchBox = new JPanel(new BorderLayout(5, 0));
		pnlSearchBox.setBackground(Color.WHITE);
		pnlSearchBox.setBorder(BorderFactory.createCompoundBorder(
				BorderFactory.createLineBorder(new Color(210, 210, 210)), new EmptyBorder(0, 10, 0, 10)));

		JLabel lblSearchIcon = new JLabel();

		try {
			java.net.URL searchURL = getClass().getResource("/icon/ic_timkiem.png");
			if (searchURL != null) {
				Image img = new ImageIcon(searchURL).getImage().getScaledInstance(16, 16, Image.SCALE_SMOOTH);
				lblSearchIcon.setIcon(new ImageIcon(img));
			}
		} catch (Exception e) {
			e.printStackTrace();
		}

		txtSearch = new JTextField() {

			private static final long serialVersionUID = 1L;

			@Override
			protected void paintComponent(Graphics g) {
				super.paintComponent(g);
				if (getText().isEmpty()) {
					Graphics2D g2 = (Graphics2D) g.create();
					g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
					g2.setColor(Color.GRAY);
					g2.setFont(getFont());
					FontMetrics fm = g2.getFontMetrics();
					g2.drawString("Tìm theo mã hoặc tên khuyến mãi...", getInsets().left + 2,
							(getHeight() - fm.getHeight()) / 2 + fm.getAscent());
					g2.dispose();
				}
			}
		};

		txtSearch.setForeground(textDark);
		txtSearch.setFont(new Font("Segoe UI", Font.PLAIN, 13));
		txtSearch.setBorder(null);
		txtSearch.setBackground(Color.WHITE);

		pnlSearchBox.add(lblSearchIcon, BorderLayout.WEST);
		pnlSearchBox.add(txtSearch, BorderLayout.CENTER);

		gbcTop.gridx = 0;
		gbcTop.weightx = 2.5;
		pnlFilterTop.add(createFilterItem(" ", pnlSearchBox, 260), gbcTop);
		gbcTop.weightx = 1.0;

		// Lọc trạng thái

		cbStatus = new JComboBox<>(
				new String[] { "Tất cả trạng thái", "Đang diễn ra", "Sắp diễn ra", "Đã kết thúc", "Đã hủy" });
		cbStatus.setBackground(Color.WHITE);
		gbcTop.gridx = 1;
		pnlFilterTop.add(createFilterItem("Trạng thái", cbStatus, 130), gbcTop);

		// Lọc loại khuyến mãi

		cbType = new JComboBox<>(
				new String[] { "Tất cả", KhuyenMai.LOAI_PHAN_TRAM, KhuyenMai.LOAI_TIEN_MAT, KhuyenMai.LOAI_TANG_SP });
		cbType.setBackground(Color.WHITE);
		gbcTop.gridx = 2;
		pnlFilterTop.add(createFilterItem("Loại khuyến mãi", cbType, 130), gbcTop);

		// Lọc giá trị

		cbValue = new JComboBox<>(new String[] { "Tất cả", "Dưới 50k", "50k - 200k", "Trên 200k" });
		cbValue.setBackground(Color.WHITE);
		gbcTop.gridx = 3;
		pnlFilterTop.add(createFilterItem("Giá trị giảm", cbValue, 130), gbcTop);

		// Ngày bắt đầu (để trống = không lọc, nhập xong nhấn Enter)

		txtFromDate = new JTextField();
		txtFromDate.setBackground(Color.WHITE);
		txtFromDate.setToolTipText("dd/MM/yyyy - nhấn Enter để lọc, để trống để bỏ lọc");
		gbcTop.gridx = 4;
		pnlFilterTop.add(createFilterItem("Từ ngày", txtFromDate, 110), gbcTop);

		// Ngày kết thúc

		txtToDate = new JTextField();
		txtToDate.setBackground(Color.WHITE);
		txtToDate.setToolTipText("dd/MM/yyyy - nhấn Enter để lọc, để trống để bỏ lọc");
		gbcTop.gridx = 5;
		gbcTop.insets = new Insets(0, 0, 0, 0);
		pnlFilterTop.add(createFilterItem("Đến ngày", txtToDate, 110), gbcTop);

		// Nút thêm

		JPanel pnlFilterBottom = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
		pnlFilterBottom.setOpaque(false);
		pnlFilterBottom.setComponentOrientation(ComponentOrientation.LEFT_TO_RIGHT);

		btnAdd = new JButton("Thêm khuyến mãi");

		try {
			java.net.URL addURL = getClass().getResource("/icon/ic_them.png");
			if (addURL != null) {
				Image img = new ImageIcon(addURL).getImage().getScaledInstance(16, 16, Image.SCALE_SMOOTH);
				btnAdd.setIcon(new ImageIcon(img));
				btnAdd.setIconTextGap(8);
			}
		} catch (Exception e) {
			e.printStackTrace();
		}

		btnAdd.setBackground(colorBlue);
		btnAdd.setForeground(Color.WHITE);
		btnAdd.setFont(new Font("Segoe UI", Font.BOLD, 13));
		btnAdd.setFocusPainted(false);
		btnAdd.setBorderPainted(false);
		btnAdd.setPreferredSize(new Dimension(175, 36));
		btnAdd.setCursor(new Cursor(Cursor.HAND_CURSOR));

		if (PhienDangNhap.isQuanLy()) {
			pnlFilterBottom.add(btnAdd);
			pnlFilterBottom.add(javax.swing.Box.createHorizontalStrut(10));
		}

		// Nút bỏ lọc: đưa toàn bộ bộ lọc về mặc định
		btnClearFilter = new JButton("Bỏ lọc");
		btnClearFilter.setBackground(Color.WHITE);
		btnClearFilter.setForeground(textDark);
		btnClearFilter.setFont(new Font("Segoe UI", Font.BOLD, 13));
		btnClearFilter.setFocusPainted(false);
		btnClearFilter.setBorder(BorderFactory.createLineBorder(new Color(210, 210, 210)));
		btnClearFilter.setPreferredSize(new Dimension(100, 36));
		btnClearFilter.setCursor(new Cursor(Cursor.HAND_CURSOR));
		btnClearFilter.setToolTipText("Xóa tất cả điều kiện lọc");

		pnlFilterBottom.add(btnClearFilter);

		pnlFilter.add(pnlFilterTop, BorderLayout.CENTER);
		pnlFilter.add(pnlFilterBottom, BorderLayout.SOUTH);

		add(pnlFilter, BorderLayout.NORTH);

		// ==========================================
		// 2. BẢNG DANH SÁCH KHUYẾN MÃI
		// ==========================================

		RoundedPanel pnlTableContainer = new RoundedPanel(12, bgWhite);
		pnlTableContainer.setLayout(new BorderLayout());
		pnlTableContainer.setBorder(new EmptyBorder(15, 15, 15, 15));

		lblTableTitle = new JLabel(
				"<html><span style='color:#1e3a8a; font-size:14px;'>" + "<b>Danh sách khuyến mãi</b></span> "
						+ "<span style='color:#6b7280; font-size:11px;'>" + "(Tổng: 0 chương trình)</span></html>");
		lblTableTitle.setBorder(new EmptyBorder(0, 0, 15, 0));
		pnlTableContainer.add(lblTableTitle, BorderLayout.NORTH);

		String[] columns = { "STT", "Mã KM", "Tên chương trình", "Loại KM", "Giá trị giảm", "Thời gian áp dụng",
				"Trạng thái", "Thao tác" };

		model = new DefaultTableModel(columns, 0) {

			private static final long serialVersionUID = 1L;

			@Override
			public boolean isCellEditable(int row, int column) {
				return false;
			}
		};

		table = new JTable(model);

		table.setRowHeight(45);
		table.setShowVerticalLines(false);
		table.setGridColor(new Color(240, 240, 240));
		table.setSelectionBackground(bgHover);
		table.setSelectionForeground(textDark);
		table.setFont(new Font("Segoe UI", Font.PLAIN, 12));

		// Không cho kéo đổi vị trí cột, vì xử lý click dựa vào vị trí cột "Thao tác"
		table.getTableHeader().setReorderingAllowed(false);
		table.getTableHeader().setBackground(new Color(248, 250, 252));
		table.getTableHeader().setForeground(textDark);
		table.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 12));
		table.getTableHeader().setPreferredSize(new Dimension(0, 40));
		table.getTableHeader().setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(230, 230, 230)));

		DefaultTableCellRenderer leftRenderer = new DefaultTableCellRenderer();
		leftRenderer.setHorizontalAlignment(JLabel.LEFT);
		table.getColumnModel().getColumn(0).setCellRenderer(leftRenderer);

		table.getColumnModel().getColumn(0).setPreferredWidth(50);
		table.getColumnModel().getColumn(1).setPreferredWidth(75);
		table.getColumnModel().getColumn(2).setPreferredWidth(180);
		table.getColumnModel().getColumn(3).setPreferredWidth(120);
		table.getColumnModel().getColumn(4).setPreferredWidth(100);
		table.getColumnModel().getColumn(5).setPreferredWidth(170);
		table.getColumnModel().getColumn(6).setPreferredWidth(120);
		table.getColumnModel().getColumn(7).setPreferredWidth(110);

		table.getColumnModel().getColumn(COT_THAO_TAC).setCellRenderer(new ActionRenderer());

		JScrollPane scrollPane = new JScrollPane(table);
		scrollPane.setBorder(BorderFactory.createEmptyBorder());
		scrollPane.getViewport().setBackground(bgWhite);

		pnlTableContainer.add(scrollPane, BorderLayout.CENTER);

		// ==========================================
		// 3. PHÂN TRANG
		// ==========================================

		JPanel pnlPagination = new JPanel(new BorderLayout());
		pnlPagination.setBackground(bgWhite);
		pnlPagination.setBorder(new EmptyBorder(35, 0, 0, 0));

		lblInfo = new JLabel("Hiển thị 0 trong tổng số 0 chương trình");
		lblInfo.setFont(new Font("Segoe UI", Font.PLAIN, 12));
		lblInfo.setForeground(textGray);
		pnlPagination.add(lblInfo, BorderLayout.WEST);

		pnlPages = new JPanel(new FlowLayout(FlowLayout.RIGHT, 5, 0));
		pnlPages.setBackground(bgWhite);
		pnlPagination.add(pnlPages, BorderLayout.EAST);

		pnlTableContainer.add(pnlPagination, BorderLayout.SOUTH);

		add(pnlTableContainer, BorderLayout.CENTER);

		// ==========================================
		// 4. ĐĂNG KÝ SỰ KIỆN
		// ==========================================

		btnAdd.addActionListener(this);
		btnClearFilter.addActionListener(this);
		cbStatus.addActionListener(this);
		cbType.addActionListener(this);
		cbValue.addActionListener(this);

		// Ngày: lọc khi nhấn Enter (có kiểm tra định dạng)
		txtFromDate.addActionListener(this);
		txtToDate.addActionListener(this);

		// Ô tìm kiếm: lọc ngay khi gõ
		txtSearch.getDocument().addDocumentListener(new DocumentListener() {
			@Override
			public void insertUpdate(DocumentEvent e) {
				locTheoTuKhoa();
			}

			@Override
			public void removeUpdate(DocumentEvent e) {
				locTheoTuKhoa();
			}

			@Override
			public void changedUpdate(DocumentEvent e) {
				locTheoTuKhoa();
			}
		});

		table.addMouseListener(this);

		// Đổi con trỏ thành bàn tay khi rê chuột vào cột "Thao tác"
		table.addMouseMotionListener(new MouseMotionAdapter() {
			@Override
			public void mouseMoved(MouseEvent e) {
				int row = table.rowAtPoint(e.getPoint());
				int col = table.columnAtPoint(e.getPoint());
				boolean tren = row >= 0 && col == COT_THAO_TAC && (viTriBatDau + row) < dsHienThi.size();
				table.setCursor(Cursor.getPredefinedCursor(tren ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
			}
		});

		loadDuLieu();
	}

	// ==========================================
	// TẠO Ô LỌC
	// ==========================================

	private JPanel createFilterItem(String title, JComponent comp, int width) {

		JPanel pnl = new JPanel(new BorderLayout(0, 5));
		pnl.setOpaque(false);

		JLabel lbl = new JLabel(title.trim().isEmpty() ? " " : title);
		lbl.setFont(new Font("Segoe UI", Font.BOLD, 11));
		lbl.setForeground(textDark);

		comp.setPreferredSize(new Dimension(width, 36));

		pnl.add(lbl, BorderLayout.NORTH);
		pnl.add(comp, BorderLayout.CENTER);

		pnl.setMinimumSize(new Dimension(width, 56));
		pnl.setPreferredSize(new Dimension(width, 56));

		return pnl;
	}

	// ==========================================
	// XỬ LÝ SỰ KIỆN
	// ==========================================

	@Override
	public void actionPerformed(ActionEvent e) {

		Object o = e.getSource();

		if (o == btnAdd) {
			moForm(MODE_THEM, null);
			return;
		}

		if (o == btnClearFilter) {
			boLoc();
			return;
		}

		// Kiểm tra ngày lọc trước khi lọc
		if (o == txtFromDate || o == txtToDate) {
			if (!ngayLocHopLe()) {
				return;
			}
		}

		trangHienTai = 1;
		locDuLieu();
	}

	// Đưa toàn bộ bộ lọc về mặc định rồi hiển thị lại toàn bộ danh sách
	private void boLoc() {
		txtSearch.setText("");
		cbStatus.setSelectedIndex(0);
		cbType.setSelectedIndex(0);
		cbValue.setSelectedIndex(0);
		txtFromDate.setText("");
		txtToDate.setText("");
		trangHienTai = 1;
		locDuLieu();
	}

	private void locTheoTuKhoa() {
		trangHienTai = 1;
		locDuLieu();
	}

	// Kiểm tra 2 ô ngày dùng để lọc (cho phép để trống)
	private boolean ngayLocHopLe() {
		String tu = txtFromDate.getText().trim();
		String den = txtToDate.getText().trim();

		if (!tu.isEmpty() && parseNgay(tu) == null) {
			JOptionPane.showMessageDialog(this, "\"Từ ngày\" phải đúng định dạng dd/MM/yyyy!");
			txtFromDate.requestFocus();
			return false;
		}
		if (!den.isEmpty() && parseNgay(den) == null) {
			JOptionPane.showMessageDialog(this, "\"Đến ngày\" phải đúng định dạng dd/MM/yyyy!");
			txtToDate.requestFocus();
			return false;
		}
		if (!tu.isEmpty() && !den.isEmpty() && parseNgay(den).isBefore(parseNgay(tu))) {
			JOptionPane.showMessageDialog(this, "\"Đến ngày\" phải sau hoặc bằng \"Từ ngày\"!");
			return false;
		}
		return true;
	}

	// ==========================================
	// FORM THÊM / SỬA / XEM KHUYẾN MÃI
	// ==========================================

	private void moForm(int mode, KhuyenMai km) {
		Window owner = SwingUtilities.getWindowAncestor(this);
		String tieuDe = (mode == MODE_THEM) ? "Thêm khuyến mãi"
				: (mode == MODE_SUA ? "Cập nhật khuyến mãi" : "Chi tiết khuyến mãi");
		String moTa = (mode == MODE_THEM) ? "Nhập thông tin chương trình khuyến mãi mới"
				: (mode == MODE_SUA ? "Chỉnh sửa thông tin chương trình khuyến mãi"
						: "Thông tin chi tiết chương trình");

		JDialog dialog = new JDialog(owner, tieuDe, Dialog.ModalityType.APPLICATION_MODAL);
		dialog.setSize(660, 680);
		dialog.setLocationRelativeTo(this);
		dialog.setResizable(false);

		// Khung nền xám nhạt bao ngoài giống ảnh mẫu
		JPanel root = new JPanel(new BorderLayout(0, 8));
		root.setBackground(bgMain);
		root.setBorder(new EmptyBorder(10, 14, 10, 14));
		dialog.setContentPane(root);

		Color borderLine = new Color(216, 222, 232);
		Color disabledBg = new Color(245, 247, 250);
		Font fontLabel = new Font("Segoe UI", Font.BOLD, 12);
		Font fontInput = new Font("Segoe UI", Font.PLAIN, 13);

		// 1. Header Card (bo góc trắng)
		RoundedPanel header = new RoundedPanel(12, bgWhite);
		header.setLayout(new GridLayout(2, 1, 0, 4));
		header.setBorder(new EmptyBorder(10, 18, 10, 28));
		JLabel lblTitle = new JLabel(tieuDe);
		lblTitle.setFont(new Font("Segoe UI", Font.BOLD, 18));
		lblTitle.setForeground(Color.BLUE);
		JLabel lblSub = new JLabel(moTa);
		lblSub.setFont(new Font("Segoe UI", Font.PLAIN, 12));
		lblSub.setForeground(textGray);
		header.add(lblTitle);
		header.add(lblSub);
		root.add(header, BorderLayout.NORTH);

		// 2. Các trường nhập liệu
		JTextField txtMa = new JTextField();
		txtMa.setEditable(false);
		txtMa.setBackground(disabledBg);
		txtMa.setForeground(new Color(71, 85, 105));

		JTextField txtTrangThai = new JTextField("Tự động theo ngày áp dụng");
		txtTrangThai.setEditable(false);
		txtTrangThai.setBackground(disabledBg);
		txtTrangThai.setForeground(textGray);

		JTextField txtTen = new JTextField();
		JComboBox<String> cboLoai = new JComboBox<>(LOAI_KM);
		JTextField txtGiaTri = new JTextField();

		JDateChooser dcBatDau = new JDateChooser();
		dcBatDau.setDateFormatString("dd/MM/yyyy");
		JDateChooser dcKetThuc = new JDateChooser();
		dcKetThuc.setDateFormatString("dd/MM/yyyy");

		JComboBox<String> cboPhamVi = new JComboBox<>(
				new String[] { "Hóa đơn", "Danh mục sản phẩm", "Sản phẩm cụ thể" });
		JComboBox<String> cboDoiTuong = new JComboBox<>(new String[] { "Tất cả khách hàng", "Theo hạng thành viên" });
		
		JTextField txtHoaDonToiThieu = new JTextField();
		txtHoaDonToiThieu.setToolTipText("Để trống hoặc nhập 0 nếu áp dụng cho tất cả hóa đơn");

		String[] dsHang = { "Member", "Silver", "Gold", "Diamond" };
		List<JCheckBox> dsCheckBoxHang = new ArrayList<>();
		JPanel pnlHangTV = new JPanel(new FlowLayout(FlowLayout.LEFT, 16, 6));
		pnlHangTV.setBackground(new Color(248, 250, 252));
		pnlHangTV.setBorder(BorderFactory.createLineBorder(borderLine));

		for (String hang : dsHang) {
			JCheckBox cb = new JCheckBox(hang);
			cb.setOpaque(false);
			cb.setFont(new Font("Segoe UI", Font.PLAIN, 12));
			cb.setForeground(new Color(71, 85, 105));
			dsCheckBoxHang.add(cb);
			pnlHangTV.add(cb);
		}

		// Style đồng bộ cho các ô nhập
		Dimension fieldSize = new Dimension(260, 36);
		javax.swing.border.Border inputBorder = BorderFactory
				.createCompoundBorder(BorderFactory.createLineBorder(borderLine), new EmptyBorder(0, 10, 0, 10));

		for (JTextField tf : new JTextField[] { txtMa, txtTrangThai, txtTen, txtGiaTri }) {
			tf.setFont(fontInput);
			tf.setBorder(inputBorder);
			tf.setPreferredSize(fieldSize);
		}
		for (JComboBox<String> cb : new JComboBox[] { cboLoai, cboPhamVi, cboDoiTuong }) {
			cb.setFont(fontInput);
			cb.setBackground(bgWhite);
			cb.setBorder(BorderFactory.createLineBorder(borderLine));
			cb.setPreferredSize(fieldSize);
		}
		for (JDateChooser dc : new JDateChooser[] { dcBatDau, dcKetThuc }) {
			dc.setFont(fontInput);
			dc.setPreferredSize(fieldSize);
			dc.setBackground(bgWhite);
			if (dc.getDateEditor().getUiComponent() instanceof JTextField editor) {
				editor.setBorder(inputBorder);
				editor.setBackground(bgWhite);
			}
		}
		for (JTextField tf : new JTextField[] { txtMa, txtTrangThai, txtTen, txtGiaTri, txtHoaDonToiThieu }) {
			tf.setFont(fontInput);
			tf.setBorder(inputBorder);
			tf.setPreferredSize(fieldSize);
		}

		JCheckBox chkTatCaDM = new JCheckBox("Tất cả loại sản phẩm");
		chkTatCaDM.setOpaque(false);
		chkTatCaDM.setFont(new Font("Segoe UI", Font.PLAIN, 12));
		chkTatCaDM.setForeground(textDark);

		JPanel pnlDanhMuc = new JPanel(new GridLayout(0, 2, 12, 8));
		pnlDanhMuc.setBackground(new Color(248, 250, 252));
		pnlDanhMuc.setBorder(new EmptyBorder(10, 12, 10, 12));

		List<JCheckBox> dsCheckBoxDM = new ArrayList<>();
		for (DanhMuc dm : km_dao.layDanhSachDanhMuc()) {
			JCheckBox cb = new JCheckBox(dm.getTenDanhMuc());
			cb.setOpaque(false);
			cb.setFont(new Font("Segoe UI", Font.PLAIN, 12));
			cb.setForeground(new Color(71, 85, 105));
			dsCheckBoxDM.add(cb);
			pnlDanhMuc.add(cb);
		}

		// Danh sách sản phẩm cụ thể (hỗ trợ tìm kiếm nhanh & tick chọn, giữ trạng thái khi lọc)
		Set<String> skuDaChon = new LinkedHashSet<>();
		List<JCheckBox> dsCheckBoxSP = new ArrayList<>();
		JLabel lblDaChonSP = new JLabel("Đã chọn: 0 sản phẩm");
		lblDaChonSP.setFont(new Font("Segoe UI", Font.BOLD, 12));
		lblDaChonSP.setForeground(colorBlue);

		JTextField txtTimSP = new JTextField() {
			private static final long serialVersionUID = 1L;
			@Override
			protected void paintComponent(Graphics g) {
				super.paintComponent(g);
				if (getText().isEmpty()) {
					Graphics2D g2 = (Graphics2D) g.create();
					g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
					g2.setColor(Color.GRAY);
					g2.setFont(getFont());
					FontMetrics fm = g2.getFontMetrics();
					g2.drawString("Tìm nhanh theo tên sản phẩm hoặc mã SKU...", getInsets().left + 2,
							(getHeight() - fm.getHeight()) / 2 + fm.getAscent());
					g2.dispose();
				}
			}
		};
		txtTimSP.setFont(fontInput);
		txtTimSP.setBorder(inputBorder);
		txtTimSP.setPreferredSize(new Dimension(560, 32));
		txtTimSP.setBackground(bgWhite);

		JPanel pnlSanPham = new JPanel();
		pnlSanPham.setLayout(new javax.swing.BoxLayout(pnlSanPham, javax.swing.BoxLayout.Y_AXIS));
		pnlSanPham.setBackground(new Color(248, 250, 252));
		pnlSanPham.setBorder(new EmptyBorder(6, 10, 6, 10));

		Runnable capNhatDemSP = () -> lblDaChonSP.setText("Đã chọn: " + skuDaChon.size() + " sản phẩm");

		List<SanPham> dsSanPham = new ArrayList<>();
		try {
			dsSanPham = sp_dao.layTatCa();
		} catch (Exception ignored) {
		}
		for (SanPham sp : dsSanPham) {
			String sku = sp.getSku() != null ? sp.getSku().trim() : "";
			String tenSP = sp.getTen() != null ? sp.getTen().trim() : "";
			if (sku.isEmpty()) continue;
			JCheckBox cb = new JCheckBox(sku + " - " + tenSP);
			cb.setOpaque(false);
			cb.setFont(new Font("Segoe UI", Font.PLAIN, 12));
			cb.setForeground(new Color(71, 85, 105));
			cb.setAlignmentX(Component.LEFT_ALIGNMENT);
			cb.setBorder(new EmptyBorder(3, 0, 3, 0));
			cb.putClientProperty("sku", sku);
			cb.putClientProperty("searchKey", (sku + " " + tenSP).toLowerCase(Locale.ROOT));
			cb.addActionListener(ev -> {
				if (cb.isSelected()) skuDaChon.add(sku);
				else skuDaChon.remove(sku);
				capNhatDemSP.run();
			});
			dsCheckBoxSP.add(cb);
			pnlSanPham.add(cb);
		}

		Runnable locDanhSachSP = () -> {
			String kw = txtTimSP.getText().trim().toLowerCase(Locale.ROOT);
			pnlSanPham.removeAll();
			for (JCheckBox cb : dsCheckBoxSP) {
				String key = String.valueOf(cb.getClientProperty("searchKey"));
				if (kw.isEmpty() || key.contains(kw)) {
					pnlSanPham.add(cb);
				}
			}
			pnlSanPham.revalidate();
			pnlSanPham.repaint();
		};
		txtTimSP.getDocument().addDocumentListener(new DocumentListener() {
			@Override public void insertUpdate(DocumentEvent e) { locDanhSachSP.run(); }
			@Override public void removeUpdate(DocumentEvent e) { locDanhSachSP.run(); }
			@Override public void changedUpdate(DocumentEvent e) { locDanhSachSP.run(); }
		});

		// Đổ dữ liệu ban đầu
		if (mode == MODE_THEM) {
			String maMoi = km_dao.taoMaMoi();
			if (maMoi == null) {
				JOptionPane.showMessageDialog(this, "Không tạo được mã khuyến mãi!", "Lỗi", JOptionPane.ERROR_MESSAGE);
				return;
			}
			txtMa.setText(maMoi);
		} else {
			txtMa.setText(km.getMaKM());
			txtTen.setText(km.getTenKM());
			cboLoai.setSelectedItem(km.getLoaiKM());
			txtGiaTri.setText(BigDecimal.valueOf(km.getGiaTriGiam()).stripTrailingZeros().toPlainString());
			if (km.getThoigianBatDau() != null)
				dcBatDau.setDate(km.getThoigianBatDau());
			if (km.getThoigianKetThuc() != null)
				dcKetThuc.setDate(km.getThoigianKetThuc());
			txtTrangThai.setText(km.getTrangThai());

			String dt = km.getDoiTuongApDung() == null ? "" : km.getDoiTuongApDung().trim();
			if (dt.isEmpty() || dt.equalsIgnoreCase("Tất cả khách hàng")) {
				cboDoiTuong.setSelectedItem("Tất cả khách hàng");
			} else {
				cboDoiTuong.setSelectedItem("Theo hạng thành viên");
				for (JCheckBox cb : dsCheckBoxHang) {
					if (dt.toLowerCase().contains(cb.getText().toLowerCase())) {
						cb.setSelected(true);
					}
				}
			}

			String pv = km.getPhamViApDung() == null ? "" : km.getPhamViApDung().trim();
			if (pv.isEmpty() || pv.equalsIgnoreCase("Toàn hệ thống") || pv.toLowerCase().startsWith("hóa đơn")) {
				cboPhamVi.setSelectedItem("Hóa đơn");
				String soTien = pv.replaceAll("[^0-9]", "");
				if (!soTien.isEmpty()) {
					txtHoaDonToiThieu.setText(soTien);
				}
			} else if (pv.toLowerCase(Locale.ROOT).startsWith("sp:")) {
				cboPhamVi.setSelectedItem("Sản phẩm cụ thể");
				Set<String> savedSkus = new LinkedHashSet<>();
				for (String s : pv.substring(3).split(",")) {
					String clean = s.trim();
					if (!clean.isEmpty()) savedSkus.add(clean.toLowerCase(Locale.ROOT));
				}
				for (JCheckBox cb : dsCheckBoxSP) {
					String sku = String.valueOf(cb.getClientProperty("sku"));
					if (savedSkus.contains(sku.toLowerCase(Locale.ROOT))) {
						cb.setSelected(true);
						skuDaChon.add(sku);
					}
				}
				capNhatDemSP.run();
			} else {
				cboPhamVi.setSelectedItem("Danh mục sản phẩm");
				if (pv.equalsIgnoreCase("Tất cả loại sản phẩm")) {
					chkTatCaDM.setSelected(true);
					for (JCheckBox cb : dsCheckBoxDM)
						cb.setSelected(true);
				} else {
					for (JCheckBox cb : dsCheckBoxDM) {
						if (pv.toLowerCase().contains(cb.getText().toLowerCase()))
							cb.setSelected(true);
					}
				}
			}
		}

		// 3. Body Card (bo góc trắng, chứa form 2 cột)
		RoundedPanel bodyCard = new RoundedPanel(12, bgWhite);
		bodyCard.setLayout(new BorderLayout(0, 12));
		bodyCard.setBorder(new EmptyBorder(18, 20, 14, 20));

		JPanel form = new JPanel(new GridBagLayout());
		form.setOpaque(false);
		GridBagConstraints g = new GridBagConstraints();
		g.fill = GridBagConstraints.HORIZONTAL;
		g.weightx = 0.5;

		java.util.function.Function<String, JLabel> mkLabel = text -> {
			JLabel l = new JLabel(text);
			l.setFont(fontLabel);
			l.setForeground(new Color(30, 41, 59));
			return l;
		};
		JLabel lblGiaTri = mkLabel.apply("Giá trị giảm (%)");

		// Hàm đặt nhãn sát ô nhập, tách rộng giữa các nhóm hàng
		Insets insLabelL = new Insets(8, 0, 4, 8);
		Insets insLabelR = new Insets(8, 8, 4, 0);
		Insets insFieldL = new Insets(0, 0, 4, 8);
		Insets insFieldR = new Insets(0, 8, 4, 0);

		// Hàng 0: Mã KM | Trạng thái
		g.gridy = 0;
		g.gridx = 0;
		g.insets = new Insets(0, 0, 4, 8);
		form.add(mkLabel.apply("Mã khuyến mãi"), g);
		g.gridx = 1;
		g.insets = new Insets(0, 8, 4, 0);
		form.add(mkLabel.apply("Trạng thái (tự động)"), g);
		g.gridy = 1;
		g.gridx = 0;
		g.insets = insFieldL;
		form.add(txtMa, g);
		g.gridx = 1;
		g.insets = insFieldR;
		form.add(txtTrangThai, g);

		// Hàng 1: Tên chương trình (full 2 cột)
		g.gridy = 2;
		g.gridx = 0;
		g.gridwidth = 2;
		g.insets = new Insets(8, 0, 4, 0);
		form.add(mkLabel.apply("Tên chương trình"), g);
		g.gridy = 3;
		g.insets = new Insets(0, 0, 4, 0);
		form.add(txtTen, g);

		// Hàng 2: Loại KM | Giá trị giảm
		g.gridwidth = 1;
		g.gridy = 4;
		g.gridx = 0;
		g.insets = insLabelL;
		form.add(mkLabel.apply("Loại khuyến mãi"), g);
		g.gridx = 1;
		g.insets = insLabelR;
		form.add(lblGiaTri, g);
		g.gridy = 5;
		g.gridx = 0;
		g.insets = insFieldL;
		form.add(cboLoai, g);
		g.gridx = 1;
		g.insets = insFieldR;
		form.add(txtGiaTri, g);

		// Hàng 3: Ngày bắt đầu | Ngày kết thúc
		g.gridy = 6;
		g.gridx = 0;
		g.insets = insLabelL;
		form.add(mkLabel.apply("Ngày bắt đầu"), g);
		g.gridx = 1;
		g.insets = insLabelR;
		form.add(mkLabel.apply("Ngày kết thúc"), g);
		g.gridy = 7;
		g.gridx = 0;
		g.insets = insFieldL;
		form.add(dcBatDau, g);
		g.gridx = 1;
		g.insets = insFieldR;
		form.add(dcKetThuc, g);

		// Hàng 4: Phạm vi | Đối tượng
		g.gridy = 8;
		g.gridx = 0;
		g.insets = insLabelL;
		form.add(mkLabel.apply("Phạm vi áp dụng"), g);
		g.gridx = 1;
		g.insets = insLabelR;
		form.add(mkLabel.apply("Đối tượng áp dụng"), g);
		g.gridy = 9;
		g.gridx = 0;
		g.insets = insFieldL;
		form.add(cboPhamVi, g);
		g.gridx = 1;
		g.insets = insFieldR;
		form.add(cboDoiTuong, g);

		// Hàng 5: Hạng thành viên áp dụng (full 2 cột)
		g.gridy = 10;
		g.gridx = 0;
		g.gridwidth = 2;
		g.weighty = 0;
		g.fill = GridBagConstraints.HORIZONTAL;
		g.insets = new Insets(8, 0, 4, 0);
		form.add(mkLabel.apply("Hạng thành viên áp dụng"), g);

		g.gridy = 11;
		g.insets = new Insets(0, 0, 4, 0);
		form.add(pnlHangTV, g);

		// Card 1: Hóa đơn (ô nhập giá trị tối thiểu)
		JPanel cardHoaDon = new JPanel(new BorderLayout());
		cardHoaDon.setOpaque(false);
		JPanel pnlMinHD = new JPanel(new BorderLayout(0, 6));
		pnlMinHD.setOpaque(false);
		pnlMinHD.add(mkLabel.apply("Giá trị hóa đơn tối thiểu (VNĐ - để trống nếu áp dụng mọi hóa đơn)"), BorderLayout.NORTH);
		pnlMinHD.add(txtHoaDonToiThieu, BorderLayout.CENTER);
		cardHoaDon.add(pnlMinHD, BorderLayout.NORTH);

		// Card 2: Danh mục sản phẩm (header + danh sách checkbox)
		JPanel cardDanhMuc = new JPanel(new BorderLayout(0, 4));
		cardDanhMuc.setOpaque(false);

		JPanel pnlDMHeader = new JPanel(new BorderLayout());
		pnlDMHeader.setOpaque(false);
		pnlDMHeader.add(mkLabel.apply("Loại sản phẩm áp dụng"), BorderLayout.WEST);
		pnlDMHeader.add(chkTatCaDM, BorderLayout.EAST);

		JScrollPane spDM = new JScrollPane(pnlDanhMuc);
		spDM.setMinimumSize(new Dimension(560, 100));
		spDM.setPreferredSize(new Dimension(560, 110));
		spDM.setBorder(BorderFactory.createLineBorder(borderLine));
		spDM.getViewport().setBackground(new Color(248, 250, 252));

		cardDanhMuc.add(pnlDMHeader, BorderLayout.NORTH);
		cardDanhMuc.add(spDM, BorderLayout.CENTER);

		// Card 3: Sản phẩm cụ thể (ô tìm kiếm nhanh + danh sách checkbox sản phẩm)
		JPanel cardSanPham = new JPanel(new BorderLayout(0, 6));
		cardSanPham.setOpaque(false);

		JPanel pnlSPTop = new JPanel(new BorderLayout(0, 6));
		pnlSPTop.setOpaque(false);
		JPanel pnlSPHeader = new JPanel(new BorderLayout());
		pnlSPHeader.setOpaque(false);
		pnlSPHeader.add(mkLabel.apply("Sản phẩm áp dụng (tick chọn)"), BorderLayout.WEST);
		pnlSPHeader.add(lblDaChonSP, BorderLayout.EAST);
		pnlSPTop.add(pnlSPHeader, BorderLayout.NORTH);
		pnlSPTop.add(txtTimSP, BorderLayout.SOUTH);

		JScrollPane spSP = new JScrollPane(pnlSanPham);
		spSP.setMinimumSize(new Dimension(560, 100));
		spSP.setPreferredSize(new Dimension(560, 120));
		spSP.setBorder(BorderFactory.createLineBorder(borderLine));
		spSP.getViewport().setBackground(new Color(248, 250, 252));
		spSP.getVerticalScrollBar().setUnitIncrement(14);

		cardSanPham.add(pnlSPTop, BorderLayout.NORTH);
		cardSanPham.add(spSP, BorderLayout.CENTER);

		// Gộp 3 card vào cùng 1 khung chuyển đổi
		CardLayout cardPhamVi = new CardLayout();
		JPanel pnlPhamViChiTiet = new JPanel(cardPhamVi);
		pnlPhamViChiTiet.setOpaque(false);
		pnlPhamViChiTiet.add(cardHoaDon, "HOA_DON");
		pnlPhamViChiTiet.add(cardDanhMuc, "DANH_MUC");
		pnlPhamViChiTiet.add(cardSanPham, "SAN_PHAM");

		g.gridy = 12;
		g.gridx = 0;
		g.gridwidth = 2;
		g.weighty = 1.0;
		g.fill = GridBagConstraints.BOTH;
		g.insets = new Insets(10, 0, 0, 0);
		form.add(pnlPhamViChiTiet, g);
		
		JScrollPane spForm = new JScrollPane(form);
		spForm.setBorder(null);
		spForm.setOpaque(false);
		spForm.getViewport().setOpaque(false);
		spForm.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
		spForm.getVerticalScrollBar().setUnitIncrement(16);

		bodyCard.add(spForm, BorderLayout.CENTER);

		// 4. Tương tác động
		Runnable capNhatGiaTri = () -> {
			String loai = String.valueOf(cboLoai.getSelectedItem());
			boolean tang = KhuyenMai.LOAI_TANG_SP.equals(loai);
			lblGiaTri.setText(KhuyenMai.LOAI_PHAN_TRAM.equals(loai) ? "Giá trị giảm (%)" : "Giá trị giảm (VND)");
			if (tang)
				txtGiaTri.setText("0");
			txtGiaTri.setEnabled(!tang && mode != MODE_XEM);
			txtGiaTri.setBackground((!tang && mode != MODE_XEM) ? bgWhite : disabledBg);
		};
		cboLoai.addActionListener(ev -> capNhatGiaTri.run());
		capNhatGiaTri.run();

		Runnable capNhatDanhMuc = () -> {
			String pvChon = String.valueOf(cboPhamVi.getSelectedItem());
			boolean laDM = "Danh mục sản phẩm".equals(pvChon);
			boolean laSP = "Sản phẩm cụ thể".equals(pvChon);
			boolean laHD = !laDM && !laSP;

			cardPhamVi.show(pnlPhamViChiTiet, laSP ? "SAN_PHAM" : (laDM ? "DANH_MUC" : "HOA_DON"));

			boolean moDM = laDM && mode != MODE_XEM;
			chkTatCaDM.setEnabled(moDM);
			for (JCheckBox cb : dsCheckBoxDM)
				cb.setEnabled(moDM);

			boolean moSP = laSP && mode != MODE_XEM;
			txtTimSP.setEditable(laSP);
			txtTimSP.setBackground(laSP ? bgWhite : disabledBg);
			for (JCheckBox cb : dsCheckBoxSP)
				cb.setEnabled(moSP);

			txtHoaDonToiThieu.setEditable(laHD && mode != MODE_XEM);
			txtHoaDonToiThieu.setBackground((laHD && mode != MODE_XEM) ? bgWhite : disabledBg);
		};
		cboPhamVi.addActionListener(ev -> capNhatDanhMuc.run());
		capNhatDanhMuc.run();
		
		Runnable capNhatHangTV = () -> {
			boolean mo = "Theo hạng thành viên".equals(cboDoiTuong.getSelectedItem()) && mode != MODE_XEM;
			for (JCheckBox cb : dsCheckBoxHang) {
				cb.setEnabled(mo);
			}
		};
		cboDoiTuong.addActionListener(ev -> capNhatHangTV.run());
		capNhatHangTV.run();

		chkTatCaDM.addActionListener(ev -> {
			for (JCheckBox cb : dsCheckBoxDM)
				cb.setSelected(chkTatCaDM.isSelected());
		});

		if (mode == MODE_XEM) {
			txtTen.setEditable(false);
			txtTen.setBackground(disabledBg);
			cboLoai.setEnabled(false);
			dcBatDau.setEnabled(false);
			dcKetThuc.setEnabled(false);
			cboPhamVi.setEnabled(false);
			cboDoiTuong.setEnabled(false);
		}

		// 5. Footer nằm trong đáy Body Card giống ảnh
		JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
		footer.setOpaque(false);
		footer.setBorder(new EmptyBorder(12, 0, 0, 0));

		JButton btnHuy = new JButton(mode == MODE_XEM ? "Đóng" : "Hủy");
		btnHuy.setPreferredSize(new Dimension(100, 36));
		btnHuy.setFont(new Font("Segoe UI", Font.BOLD, 13));
		btnHuy.setBackground(bgWhite);
		btnHuy.setForeground(textDark);
		btnHuy.setFocusPainted(false);
		btnHuy.setBorder(BorderFactory.createLineBorder(borderLine));
		btnHuy.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		btnHuy.addActionListener(ev -> dialog.dispose());
		footer.add(btnHuy);

		if (mode != MODE_XEM) {
			JButton btnLuu = new JButton("Lưu");
			btnLuu.setPreferredSize(new Dimension(115, 36));
			btnLuu.setFont(new Font("Segoe UI", Font.BOLD, 13));
			btnLuu.setBackground(colorBlue);
			btnLuu.setForeground(Color.WHITE);
			btnLuu.setFocusPainted(false);
			btnLuu.setBorderPainted(false);
			btnLuu.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

			btnLuu.addActionListener(ev -> {
				try {
					String ten = txtTen.getText().trim();
					String loai = cboLoai.getSelectedItem().toString();
					boolean tang = KhuyenMai.LOAI_TANG_SP.equals(loai);

					if (ten.isEmpty() || dcBatDau.getDate() == null || dcKetThuc.getDate() == null
							|| (!tang && txtGiaTri.getText().trim().isEmpty())) {
						JOptionPane.showMessageDialog(dialog, "Vui lòng nhập đầy đủ thông tin!");
						return;
					}

					double giaTri = 0;
					if (!tang) {
						try {
							giaTri = Double.parseDouble(txtGiaTri.getText().trim());
						} catch (NumberFormatException ex) {
							JOptionPane.showMessageDialog(dialog, "Giá trị giảm phải là số hợp lệ!");
							txtGiaTri.requestFocus();
							return;
						}
					}
					if (!tang && giaTri <= 0) {
						JOptionPane.showMessageDialog(dialog, "Giá trị giảm phải lớn hơn 0!");
						return;
					}
					if (KhuyenMai.LOAI_PHAN_TRAM.equals(loai) && giaTri > 50) {
						JOptionPane.showMessageDialog(dialog, "Phần trăm giảm không được vượt quá 50% theo quy định!");
						return;
					}

					LocalDate bd = toLocalDate(dcBatDau.getDate());
					LocalDate kt = toLocalDate(dcKetThuc.getDate());
					if (kt.isBefore(bd)) {
						JOptionPane.showMessageDialog(dialog, "Ngày kết thúc phải sau hoặc bằng ngày bắt đầu!");
						return;
					}

					String phamVi = "Hóa đơn";
					if ("Hóa đơn".equals(cboPhamVi.getSelectedItem())) {
						String minStr = txtHoaDonToiThieu.getText().trim();
						if (!minStr.isEmpty()) {
							double minHD;
							try {
								minHD = Double.parseDouble(minStr);
							} catch (NumberFormatException ex) {
								JOptionPane.showMessageDialog(dialog, "Giá trị hóa đơn tối thiểu phải là số hợp lệ!");
								txtHoaDonToiThieu.requestFocus();
								return;
							}
							if (minHD < 0) {
								JOptionPane.showMessageDialog(dialog, "Giá trị hóa đơn tối thiểu không được âm!");
								return;
							}
							if (minHD > 0) {
								phamVi = "Hóa đơn từ " + BigDecimal.valueOf(minHD).stripTrailingZeros().toPlainString() + "đ";
							}
						}
					} else if ("Sản phẩm cụ thể".equals(cboPhamVi.getSelectedItem())) {
						if (skuDaChon.isEmpty()) {
							JOptionPane.showMessageDialog(dialog, "Vui lòng chọn ít nhất 1 sản phẩm!");
							return;
						}
						phamVi = "SP: " + String.join(", ", skuDaChon);
						if (phamVi.length() > 100) {
							JOptionPane.showMessageDialog(dialog,
									"Danh sách sản phẩm đã chọn vượt quá 100 ký tự (" + phamVi.length()
											+ "/100)!\nVui lòng chọn ít sản phẩm hơn.",
									"Vượt giới hạn độ dài", JOptionPane.WARNING_MESSAGE);
							return;
						}
					} else {
						if (chkTatCaDM.isSelected()) {
							phamVi = "Tất cả loại sản phẩm";
						} else {
							List<String> daChon = new ArrayList<>();
							for (JCheckBox cb : dsCheckBoxDM) {
								if (cb.isSelected())
									daChon.add(cb.getText());
							}
							if (daChon.isEmpty()) {
								JOptionPane.showMessageDialog(dialog, "Vui lòng chọn ít nhất 1 loại sản phẩm!");
								return;
							}
							phamVi = String.join(", ", daChon);
							if (phamVi.length() > 100) {
								JOptionPane.showMessageDialog(dialog,
										"Danh sách loại sản phẩm đã chọn vượt quá 100 ký tự!\nVui lòng chọn ít danh mục hơn hoặc chọn \"Tất cả loại sản phẩm\".",
										"Vượt giới hạn độ dài", JOptionPane.WARNING_MESSAGE);
								return;
							}
						}
					}

					LocalDate homNay = LocalDate.now();
					String trangThai;
					if (mode == MODE_SUA && KhuyenMai.TT_HUY.equals(km.getTrangThai())) {
						trangThai = KhuyenMai.TT_HUY;
					} else if (homNay.isBefore(bd)) {
						trangThai = KhuyenMai.TT_CHO;
					} else if (homNay.isAfter(kt)) {
						trangThai = KhuyenMai.TT_KET_THUC;
					} else {
						trangThai = KhuyenMai.TT_DANG;
					}

					Date ngayBatDau = Date.from(bd.atStartOfDay(ZoneId.systemDefault()).toInstant());
					Date ngayKetThuc = Date.from(kt.atTime(23, 59, 59).atZone(ZoneId.systemDefault()).toInstant());
					String doiTuong = "Tất cả khách hàng";
					if ("Theo hạng thành viên".equals(cboDoiTuong.getSelectedItem())) {
						List<String> hangDaChon = new ArrayList<>();
						for (JCheckBox cb : dsCheckBoxHang) {
							if (cb.isSelected()) hangDaChon.add(cb.getText());
						}
						if (hangDaChon.isEmpty()) {
							JOptionPane.showMessageDialog(dialog, "Vui lòng chọn ít nhất 1 hạng thành viên!");
							return;
						}
						doiTuong = String.join(", ", hangDaChon);
					}

					KhuyenMai kmMoi = new KhuyenMai(txtMa.getText(), ten, loai, giaTri, ngayBatDau, ngayKetThuc,
							trangThai, phamVi, doiTuong);

					KhuyenMai trung = timKhuyenMaiTrung(kmMoi);
					if (trung != null) {
						JOptionPane.showMessageDialog(dialog,
								"Không thể lưu vì trùng thời gian, phạm vi áp dụng và cùng loại giảm % với khuyến mãi:\n\""
										+ trung.getTenKM() + "\" (" + trung.getMaKM() + ").",
								"Trùng khuyến mãi", JOptionPane.ERROR_MESSAGE);
						return;
					}

					boolean ok = (mode == MODE_THEM) ? km_dao.create(kmMoi) : km_dao.update(kmMoi);
					if (ok) {
						JOptionPane.showMessageDialog(dialog,
								(mode == MODE_THEM ? "Thêm" : "Cập nhật") + " khuyến mãi thành công!");
						dialog.dispose();
						loadDuLieu();
					} else {
						JOptionPane.showMessageDialog(dialog,
								(mode == MODE_THEM ? "Thêm" : "Cập nhật") + " khuyến mãi thất bại!");
					}
				} catch (NumberFormatException ex) {
					JOptionPane.showMessageDialog(dialog, "Giá trị giảm phải là số hợp lệ!");
				} catch (IllegalArgumentException ex) {
					JOptionPane.showMessageDialog(dialog, ex.getMessage());
				}
			});
			footer.add(btnLuu);
		}

		bodyCard.add(footer, BorderLayout.SOUTH);
		root.add(bodyCard, BorderLayout.CENTER);
		dialog.setVisible(true);
	}

	// Tìm khuyến mãi đang hoạt động bị trùng với khuyến mãi mới (bỏ qua chính nó)
	private KhuyenMai timKhuyenMaiTrung(KhuyenMai kmMoi) {
		if (!conHoatDong(kmMoi)) {
			return null;
		}
		for (KhuyenMai k : dsAll) {
			if (k.equals(kmMoi) || !conHoatDong(k)) {
				continue;
			}
			if (kmMoi.kiemTraTrungLapKM(k)) {
				return k;
			}
		}
		return null;
	}

	private boolean conHoatDong(KhuyenMai km) {
		return KhuyenMai.TT_CHO.equals(km.getTrangThai()) || KhuyenMai.TT_DANG.equals(km.getTrangThai());
	}

	// ==========================================
	// LOAD DỮ LIỆU TỪ DATABASE
	// ==========================================

	private void loadDuLieu() {
		try {
			km_dao.capNhatTrangThaiTheoThoiGian();
			dsAll = km_dao.getalltblKhuyenMai();
		} catch (Exception ex) {
			ex.printStackTrace();
		}
		if (dsAll == null) {
			dsAll = new ArrayList<>();
		}

		locDuLieu();
	}

	// ==========================================
	// LỌC DỮ LIỆU
	// ==========================================

	private void locDuLieu() {

		String kw = txtSearch.getText().trim().toLowerCase();
		String trangThai = cbStatus.getSelectedItem().toString();
		String loai = cbType.getSelectedItem().toString();

		LocalDate tuNgay = parseNgay(txtFromDate.getText());
		LocalDate denNgay = parseNgay(txtToDate.getText());

		dsHienThi = new ArrayList<>();

		for (KhuyenMai km : dsAll) {
			String maKM = km.getMaKM() == null ? "" : km.getMaKM().toLowerCase();
			String tenKM = km.getTenKM() == null ? "" : km.getTenKM().toLowerCase();
			if (!kw.isEmpty() && !maKM.contains(kw) && !tenKM.contains(kw)) {
				continue;
			}

			String trangThaiDB = trangThai;
			if ("Đang diễn ra".equals(trangThai)) {
				trangThaiDB = KhuyenMai.TT_DANG;
			} else if ("Sắp diễn ra".equals(trangThai)) {
				trangThaiDB = KhuyenMai.TT_CHO;
			}
			if (!"Tất cả trạng thái".equals(trangThai) && !trangThaiDB.equals(km.getTrangThai())) {
				continue;
			}

			if (!"Tất cả".equals(loai) && !loai.equals(km.getLoaiKM())) {
				continue;
			}
			if (!khopGiaTri(km)) {
				continue;
			}

			LocalDate ngayBatDau = km.getThoigianBatDau() == null ? null : toLocalDate(km.getThoigianBatDau());
			LocalDate ngayKetThuc = km.getThoigianKetThuc() == null ? null : toLocalDate(km.getThoigianKetThuc());
			if (tuNgay != null && ngayKetThuc != null && ngayKetThuc.isBefore(tuNgay)) {
				continue;
			}
			if (denNgay != null && ngayBatDau != null && ngayBatDau.isAfter(denNgay)) {
				continue;
			}
			dsHienThi.add(km);
		}
		hienThiBang();
	}

	// ==========================================
	// LỌC GIÁ TRỊ GIẢM
	// ==========================================

	private boolean khopGiaTri(KhuyenMai km) {
		String giaTri = cbValue.getSelectedItem().toString();

		if ("Tất cả".equals(giaTri)) {
			return true;
		}
		if (!KhuyenMai.LOAI_TIEN_MAT.equals(km.getLoaiKM())) {
			return false;
		}
		double gia = km.getGiaTriGiam();
		switch (giaTri) {
		case "Dưới 50k":
			return gia < 50000;
		case "50k - 200k":
			return gia >= 50000 && gia <= 200000;
		case "Trên 200k":
			return gia > 200000;
		default:
			return true;
		}
	}

	// ==========================================
	// CHUYỂN ĐỔI NGÀY
	// ==========================================

	private LocalDate parseNgay(String ngay) {
		try {
			if (ngay == null || ngay.trim().isEmpty()) {
				return null;
			}
			return LocalDate.parse(ngay.trim(), DATE_PARSE);
		} catch (DateTimeParseException e) {
			return null;
		}
	}

	private LocalDate toLocalDate(Date date) {
		if (date instanceof java.sql.Date) {
			return ((java.sql.Date) date).toLocalDate();
		}
		return date.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
	}

	// ==========================================
	// HIỂN THỊ DỮ LIỆU LÊN TABLE (CÓ PHÂN TRANG)
	// ==========================================

	private void hienThiBang() {

		int tong = dsHienThi.size();
		int tongTrang = Math.max(1, (int) Math.ceil((double) tong / PAGE_SIZE));

		if (trangHienTai > tongTrang) {
			trangHienTai = tongTrang;
		}
		if (trangHienTai < 1) {
			trangHienTai = 1;
		}

		viTriBatDau = (trangHienTai - 1) * PAGE_SIZE;
		int viTriKetThuc = Math.min(viTriBatDau + PAGE_SIZE, tong);

		model.setRowCount(0);

		for (int i = viTriBatDau; i < viTriKetThuc; i++) {

			KhuyenMai km = dsHienThi.get(i);
			String thoiGian = "";

			if (km.getThoigianBatDau() != null && km.getThoigianKetThuc() != null) {
				thoiGian = toLocalDate(km.getThoigianBatDau()).format(DATE_FMT) + " - "
						+ toLocalDate(km.getThoigianKetThuc()).format(DATE_FMT);
			}

			model.addRow(new Object[] { i + 1, km.getMaKM(), km.getTenKM(), tagLoai(km.getLoaiKM()), formatGiaTri(km),
					thoiGian, tagTrangThai(km.getTrangThai()), "" });
		}

		lblTableTitle.setText("<html>" + "<span style='color:#1e3a8a; font-size:14px;'>"
				+ "<b>Danh sách khuyến mãi</b></span> " + "<span style='color:#6b7280; font-size:11px;'>" + "(Tổng: "
				+ dsAll.size() + " chương trình)</span></html>");

		if (tong == 0) {
			lblInfo.setText("Hiển thị 0 trong tổng số 0 chương trình");
		} else {
			lblInfo.setText(
					"Hiển thị " + (viTriBatDau + 1) + "-" + viTriKetThuc + " trong tổng số " + tong + " chương trình");
		}

		capNhatPhanTrang(tongTrang);
	}

	// ==========================================
	// NÚT PHÂN TRANG
	// ==========================================

	private void capNhatPhanTrang(int tongTrang) {

		pnlPages.removeAll();

		pnlPages.add(taoNutTrang("<", false, trangHienTai > 1, () -> {
			trangHienTai--;
			hienThiBang();
		}));

		int dau = Math.max(1, trangHienTai - 2);
		int cuoi = Math.min(tongTrang, dau + 4);
		dau = Math.max(1, cuoi - 4);

		for (int p = dau; p <= cuoi; p++) {
			final int trang = p;
			pnlPages.add(taoNutTrang(String.valueOf(p), p == trangHienTai, true, () -> {
				trangHienTai = trang;
				hienThiBang();
			}));
		}

		pnlPages.add(taoNutTrang(">", false, trangHienTai < tongTrang, () -> {
			trangHienTai++;
			hienThiBang();
		}));

		pnlPages.revalidate();
		pnlPages.repaint();
	}

	private JButton taoNutTrang(String text, boolean active, boolean enabled, Runnable onClick) {

		JButton btn = new JButton(text);
		btn.setFocusPainted(false);
		btn.setPreferredSize(new Dimension(32, 32));
		btn.setMargin(new Insets(0, 0, 0, 0));
		btn.setEnabled(enabled);

		if (active) {
			btn.setBackground(colorBlue);
			btn.setForeground(Color.WHITE);
			btn.setBorderPainted(false);
		} else {
			btn.setBackground(bgWhite);
			btn.setForeground(textDark);
			btn.setBorder(BorderFactory.createLineBorder(new Color(230, 230, 230)));
		}

		if (enabled && !active) {
			btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
		}
		btn.addActionListener(e -> onClick.run());
		return btn;
	}

	// ==========================================
	// TẠO TAG
	// ==========================================

	private String tag(String text, String bg, String fg) {
		return "<html><span style='background-color:" + bg + "; color:" + fg
				+ "; padding:4px 10px; border-radius:12px;'>" + text + "</span></html>";
	}

	// ==========================================
	// ĐỊNH DẠNG GIÁ TRỊ GIẢM
	// ==========================================

	private String formatGiaTri(KhuyenMai km) {
		if (KhuyenMai.LOAI_PHAN_TRAM.equals(km.getLoaiKM())) {
			return BigDecimal.valueOf(km.getGiaTriGiam()).stripTrailingZeros().toPlainString() + "%";
		}
		if (KhuyenMai.LOAI_TIEN_MAT.equals(km.getLoaiKM())) {
			return String.format("%,.0fđ", km.getGiaTriGiam());
		}
		return "Tặng sản phẩm";
	}

	// ==========================================
	// TAG LOẠI KHUYẾN MÃI
	// ==========================================

	private String tagLoai(String loai) {
		if (loai == null) {
			return "";
		}
		switch (loai) {
		case KhuyenMai.LOAI_PHAN_TRAM:
			return tag(loai, "#e0f2fe", "#0284c7");
		case KhuyenMai.LOAI_TIEN_MAT:
			return tag(loai, "#f3e8ff", "#9333ea");
		default:
			return tag(loai, "#fee2e2", "#dc2626");
		}
	}

	// ==========================================
	// TAG TRẠNG THÁI
	// ==========================================

	private String tagTrangThai(String tt) {
		if (tt == null) {
			return "";
		}
		switch (tt) {
		case KhuyenMai.TT_DANG:
			return tag("Đang diễn ra", "#dcfce7", "#16a34a");
		case KhuyenMai.TT_CHO:
			return tag("Sắp diễn ra", "#e0f2fe", "#0284c7");
		case KhuyenMai.TT_KET_THUC:
			return tag("Đã kết thúc", "#f1f5f9", "#64748b");
		case KhuyenMai.TT_HUY:
			return tag("Đã hủy", "#fee2e2", "#dc2626");
		default:
			return tag(tt, "#f1f5f9", "#64748b");
		}
	}

	// ==========================================
	// SỰ KIỆN CLICK BẢNG: ô "Thao tác" chia 3 phần = Xem / Sửa / Tùy chọn
	// ==========================================

	@Override
	public void mouseClicked(MouseEvent e) {
		int row = table.rowAtPoint(e.getPoint());
		int col = table.columnAtPoint(e.getPoint());

		if (row < 0 || col != COT_THAO_TAC) {
			return;
		}

		int idx = viTriBatDau + row;
		if (idx >= dsHienThi.size()) {
			return;
		}

		Rectangle rect = table.getCellRect(row, col, false);
		int phan = Math.min(2, Math.max(0, (e.getX() - rect.x) * 3 / rect.width));

		KhuyenMai km = dsHienThi.get(idx);

		if (phan == 0 || !PhienDangNhap.isQuanLy()) {
			moForm(MODE_XEM, km);
		} else if (phan == 1) {
			moForm(MODE_SUA, km);
		} else {
			hienThiTuyChon(km, e);
		}
	}

	// Menu tùy chọn: hủy khuyến mãi (xóa mềm)
	private void hienThiTuyChon(KhuyenMai km, MouseEvent e) {
		JPopupMenu menu = new JPopupMenu();
		JMenuItem itemHuy = new JMenuItem("Hủy khuyến mãi");

		boolean daXong = KhuyenMai.TT_HUY.equals(km.getTrangThai()) || KhuyenMai.TT_KET_THUC.equals(km.getTrangThai());
		itemHuy.setEnabled(!daXong);

		itemHuy.addActionListener(ev -> {
			int confirm = JOptionPane.showConfirmDialog(this,
					"Bạn có chắc muốn hủy khuyến mãi \"" + km.getTenKM() + "\"?", "Xác nhận",
					JOptionPane.YES_NO_OPTION);

			if (confirm == JOptionPane.YES_OPTION) {
				if (km_dao.delete(km.getMaKM())) {
					JOptionPane.showMessageDialog(this, "Hủy khuyến mãi thành công!");
					loadDuLieu();
				} else {
					JOptionPane.showMessageDialog(this, "Hủy khuyến mãi thất bại!");
				}
			}
		});

		menu.add(itemHuy);
		menu.show(table, e.getX(), e.getY());
	}

	@Override
	public void mousePressed(MouseEvent e) {
	}

	@Override
	public void mouseReleased(MouseEvent e) {
	}

	@Override
	public void mouseEntered(MouseEvent e) {
	}

	@Override
	public void mouseExited(MouseEvent e) {
	}

}