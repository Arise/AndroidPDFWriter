//
//  Android PDF Writer
//  http://coderesearchlabs.com/androidpdfwriter
//
//  by Javier Santo Domingo (j-a-s-d@coderesearchlabs.com)
//

package crl.android.pdfwriter;

import android.graphics.Bitmap;

import java.util.List;

public class PDFWriter {

	private PDFDocument mDocument;
	private IndirectObject mCatalog;
	private Pages mPages;
	private Page mCurrentPage;
	private String mCurrentFontSubtype  = StandardFonts.SUBTYPE;
	private String mCurrentFontName     = StandardFonts.TIMES_ROMAN;
	private String mCurrentFontEncoding = StandardFonts.WIN_ANSI_ENCODING;
	private boolean mFontSetByUser      = false;

	public PDFWriter() {
		newDocument(PaperSize.A4_WIDTH, PaperSize.A4_HEIGHT);
	}

	public PDFWriter(int pageWidth, int pageHeight) {
		newDocument(pageWidth, pageHeight);
	}
	
	private void newDocument(int pageWidth, int pageHeight) {
		mDocument = new PDFDocument();
		mCatalog = mDocument.newIndirectObject();
		mDocument.includeIndirectObject(mCatalog);
		mPages = new Pages(mDocument, pageWidth, pageHeight);
		mDocument.includeIndirectObject(mPages.getIndirectObject());
		renderCatalog();
		newPage();
	}
	
	private void renderCatalog() {
		mCatalog.setDictionaryContent("  /Type /Catalog\n  /Pages " + mPages.getIndirectObject().getIndirectReference() + "\n");
	}
	
	public void newPage() {
		mCurrentPage = mPages.newPage();
		mDocument.includeIndirectObject(mCurrentPage.getIndirectObject());
		mPages.render();
		applyCurrentFont();
	}

	private void applyCurrentFont() {
		if (!mFontSetByUser) return;
		if (mCurrentFontEncoding != null) {
			mCurrentPage.setFont(mCurrentFontSubtype, mCurrentFontName, mCurrentFontEncoding);
		} else {
			mCurrentPage.setFont(mCurrentFontSubtype, mCurrentFontName);
		}
	}
	
	public void setCurrentPage(int pageNumber) {
		mCurrentPage = mPages.getPageAt(pageNumber);
	}
	
	public int getPageCount() {
		return mPages.getCount();
	}
	
	public void setFont(String subType, String baseFont) {
		mCurrentPage.setFont(subType, baseFont);
		mCurrentFontSubtype  = subType;
		mCurrentFontName     = baseFont;
		mCurrentFontEncoding = null;
		mFontSetByUser       = true;
	}

	public void setFont(String subType, String baseFont, String encoding) {
		mCurrentPage.setFont(subType, baseFont, encoding);
		mCurrentFontSubtype  = subType;
		mCurrentFontName     = baseFont;
		mCurrentFontEncoding = encoding;
		mFontSetByUser       = true;
	}
	
	// Returns the rendered width of text in PDF points at the given font size.
	public float measureText(int fontSize, String text) {
		return StandardFontWidths.measureText(mCurrentFontName, fontSize, text);
	}

	// Wraps text to fit within maxWidth PDF points using the current font.
	// Respects existing \n line breaks. Returns lines ready to pass to addText().
	public List<String> wrapText(int fontSize, int maxWidth, String text) {
		return StandardFontWidths.wrapText(mCurrentFontName, fontSize, maxWidth, text);
	}

	// Renders word-wrapped text starting at (x, y), stepping down by lineHeight per line.
	// Returns the Y position after the last line.
	public int addWrappedText(int x, int y, int fontSize, int lineHeight, int maxWidth, String text) {
		for (String line : wrapText(fontSize, maxWidth, text)) {
			addText(x, y, fontSize, line);
			y -= lineHeight;
		}
		return y;
	}

	// Renders word-wrapped text across multiple pages when content overflows.
	// Handles both \n paragraph breaks and long-line wrapping.
	// bottomY  : Y threshold that triggers a page break (e.g. bottom margin).
	// newPageY : Y to resume from on each new page (e.g. top margin).
	// Returns the Y position after the last line.
	public int addPagedText(int x, int y, int fontSize, int lineHeight,
	                        int maxWidth, int bottomY, int newPageY, String text) {
		for (String line : wrapText(fontSize, maxWidth, text)) {
			if (y - lineHeight < bottomY) {
				newPage();
				y = newPageY;
			}
			addText(x, y, fontSize, line);
			y -= lineHeight;
		}
		return y;
	}

	public void addRawContent(String rawContent) {
		mCurrentPage.addRawContent(rawContent);
	}

	public void addText(int leftPosition, int topPositionFromBottom, int fontSize, String text) {
		if (text != null && text.contains("\n")) {
			addMultilineText(leftPosition, topPositionFromBottom, fontSize, (int)(fontSize * 1.4f), text);
		} else {
			addText(leftPosition, topPositionFromBottom, fontSize, text, Transformation.DEGREES_0_ROTATION);
		}
	}

	public void addText(int leftPosition, int topPositionFromBottom, int fontSize, String text, String transformation) {
		mCurrentPage.addText(leftPosition, topPositionFromBottom, fontSize, text != null ? text : "", transformation);
	}

	// Renders text split on \n, stepping down by lineHeight per line.
	// Returns the Y position after the last line.
	public int addMultilineText(int x, int y, int fontSize, int lineHeight, String text) {
		for (String line : text.split("\n", -1)) {
			addText(x, y, fontSize, line);
			y -= lineHeight;
		}
		return y;
	}

	public void addTextAsHex(int leftPosition, int topPositionFromBottom, int fontSize, String hex) {
		addTextAsHex(leftPosition, topPositionFromBottom, fontSize, hex, Transformation.DEGREES_0_ROTATION);
	}
	
	public void addTextAsHex(int leftPosition, int topPositionFromBottom, int fontSize, String hex, String transformation) {
		mCurrentPage.addTextAsHex(leftPosition, topPositionFromBottom, fontSize, hex, transformation);
	}
	
	public void addLine(int fromLeft, int fromBottom, int toLeft, int toBottom) {
		mCurrentPage.addLine(fromLeft, fromBottom, toLeft, toBottom);
	}
	
	public void addRectangle(int fromLeft, int fromBottom, int toLeft, int toBottom) {
		mCurrentPage.addRectangle(fromLeft, fromBottom, toLeft, toBottom);
	}

	public void addImage(int fromLeft, int fromBottom, Bitmap bitmap) {
		addImage(fromLeft, fromBottom, bitmap, Transformation.DEGREES_0_ROTATION);
	}

	public void addImage(int fromLeft, int fromBottom, Bitmap bitmap, String transformation) {
		final XObjectImage xImage = new XObjectImage(mDocument, bitmap);
		mCurrentPage.addImage(fromLeft, fromBottom, xImage.getWidth(), xImage.getHeight(), xImage, transformation);
	}
	
	public void addImage(int fromLeft, int fromBottom, int toLeft, int toBottom, Bitmap bitmap) {
		addImage(fromLeft, fromBottom, toLeft, toBottom, bitmap, Transformation.DEGREES_0_ROTATION);
	}
	
	public void addImage(int fromLeft, int fromBottom, int toLeft, int toBottom, Bitmap bitmap, String transformation) {
		mCurrentPage.addImage(fromLeft, fromBottom, toLeft, toBottom, new XObjectImage(mDocument, bitmap), transformation);
	}
	
	public void addImageKeepRatio(int fromLeft, int fromBottom, int width, int height, Bitmap bitmap) {
		addImageKeepRatio(fromLeft, fromBottom, width, height, bitmap, Transformation.DEGREES_0_ROTATION);
	}
	
	public void addImageKeepRatio(int fromLeft, int fromBottom, int width, int height, Bitmap bitmap, String transformation) {
		final XObjectImage xImage = new XObjectImage(mDocument, bitmap);
		final float imgRatio = (float) xImage.getWidth() / (float) xImage.getHeight();
		final float boxRatio = (float) width / (float) height;
		float ratio;
		if (imgRatio < boxRatio) {
			ratio = (float) width / (float) xImage.getWidth();
		} else { 
			ratio = (float) height / (float) xImage.getHeight();
		}
		width = (int) (xImage.getWidth() * ratio);
		height = (int) (xImage.getHeight() * ratio);
		mCurrentPage.addImage(fromLeft, fromBottom, width, height, xImage, transformation);
	}
	
	public String asString() {
		mPages.render();
		return mDocument.toPDFString();
	}
}
