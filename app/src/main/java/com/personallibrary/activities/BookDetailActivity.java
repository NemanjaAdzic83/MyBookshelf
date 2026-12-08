package com.personallibrary.activities;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.datepicker.MaterialDatePicker;
import com.personallibrary.R;
import com.personallibrary.adapters.MoreByAuthorAdapter;
import com.personallibrary.databinding.ActivityBookDetailBinding;
import com.personallibrary.databinding.ItemInfoRowBinding;
import com.personallibrary.databinding.ItemNoteBinding;
import com.personallibrary.fragments.NoteSheet;
import com.personallibrary.models.Book;
import com.personallibrary.models.Note;
import com.personallibrary.utils.BookDates;
import com.personallibrary.utils.CoverLoader;
import com.personallibrary.viewmodel.BookDetailViewModel;

import java.util.List;

public class BookDetailActivity extends AppCompatActivity {

    public static final String EXTRA_BOOK_ID = "book_id";

    private ActivityBookDetailBinding binding;
    private BookDetailViewModel viewModel;
    private MoreByAuthorAdapter moreAdapter;
    private int bookId = -1;

    // Opens the edit screen. No reload in the result: onRestart() reloads the book on every return.
    private final ActivityResultLauncher<Intent> editLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(),
                    result -> { });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityBookDetailBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        viewModel = new ViewModelProvider(this).get(BookDetailViewModel.class);

        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setDisplayShowTitleEnabled(false);   // the title is drawn by CollapsingToolbarLayout
        }
        binding.toolbar.setNavigationOnClickListener(v -> finish());
        // The three-dot icon uses the theme's default (dark on paper, light in the dark theme)

        moreAdapter = new MoreByAuthorAdapter(other -> {
            Intent i = new Intent(this, BookDetailActivity.class);
            i.putExtra(EXTRA_BOOK_ID, other.getId());
            startActivity(i);
        });
        binding.rvMore.setAdapter(moreAdapter);

        bookId = getIntent().getIntExtra(EXTRA_BOOK_ID, -1);
        if (bookId == -1) { finish(); return; }

        viewModel.getBook().observe(this, this::bindBook);
        viewModel.getMoreByAuthor().observe(this, this::bindMoreByAuthor);
        viewModel.getNotes().observe(this, this::bindNotes);
        binding.btnAddNote.setOnClickListener(v -> NoteSheet.showNew(getSupportFragmentManager(), bookId));
        viewModel.getOpSuccess().observe(this, ok -> { if (ok != null && ok) finish(); });
        viewModel.loadBook(bookId);
    }

    /**
     * Back on this screen after another one (edit screen, another detail screen...): show fresh data.
     * The book may have been changed or deleted there; bindBook(null) then closes this screen, so no
     * action (e.g. adding a note) can be done on a book that no longer exists. Not called on the first start.
     */
    @Override
    protected void onRestart() {
        super.onRestart();
        if (bookId != -1) viewModel.loadBook(bookId);
    }

    // ----- toolbar menu: pencil (edit) + three dots (delete) -----
    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_book_detail, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == R.id.action_edit && bookId != -1) {
            Intent i = new Intent(this, AddBookActivity.class);
            i.putExtra(AddBookActivity.EXTRA_EDIT_BOOK_ID, bookId);
            editLauncher.launch(i);
            return true;
        }
        if (item.getItemId() == R.id.action_delete) {
            Book book = viewModel.getBook().getValue();
            if (book != null) showDeleteDialog(book);
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void bindBook(Book book) {
        if (book == null) { finish(); return; }

        binding.collapsingToolbar.setTitle(book.getTitle());
        binding.tvTitle.setText(book.getTitle());
        binding.tvAuthor.setText(book.getFullAuthorName());

        // Status chip only for wishlist books: a library book is the normal case, so no
        // "In library" chip (its colors are set in the layout)
        binding.tvStatus.setVisibility(book.isInWishlist() ? View.VISIBLE : View.GONE);

        if (book.isInWishlist()) {
            binding.btnMoveToLibrary.setVisibility(View.VISIBLE);
            binding.btnMoveToWishlist.setVisibility(View.GONE);
            binding.btnMarkRead.setVisibility(View.GONE);
            binding.ivReadStamp.setVisibility(View.GONE);
            binding.tvReadChip.setVisibility(View.GONE);
        } else {
            binding.btnMoveToLibrary.setVisibility(View.GONE);
            binding.btnMoveToWishlist.setVisibility(View.VISIBLE);
            binding.btnMarkRead.setVisibility(View.VISIBLE);
            binding.btnMarkRead.setText(book.isRead() ? R.string.mark_as_unread : R.string.mark_as_read);
            binding.ivReadStamp.setVisibility(book.isRead() ? View.VISIBLE : View.GONE);
            binding.tvReadChip.setVisibility(book.isRead() ? View.VISIBLE : View.GONE);
        }

        if (book.hasGenre()) {
            binding.tvGenreBadge.setText(book.getGenre());
            binding.tvGenreBadge.setVisibility(View.VISIBLE);
        } else {
            binding.tvGenreBadge.setVisibility(View.GONE);
        }

        // Author and genre are already shown under the title, so the table starts with the publisher
        binding.infoContainer.removeAllViews();
        if (!TextUtils.isEmpty(book.getPublisher()))
            addInfoRow(getString(R.string.info_publisher), book.getPublisher());
        if (!TextUtils.isEmpty(book.getSeries()))
            addInfoRow(getString(R.string.info_series), book.getSeries());
        if (book.getPurchaseDate() > 0)
            addInfoRow(getString(R.string.info_purchased), BookDates.format(book.getPurchaseDate()));
// Read books only. Tapping the row lets the user correct the date.
        if (!book.isInWishlist() && book.isRead()) {
            String when = book.getReadDate() > 0
                    ? BookDates.format(book.getReadDate())
                    : getString(R.string.info_tap_to_set);
            addInfoRow(getString(R.string.info_read_on), when, () -> pickReadDate(book));
        }

        CoverLoader.load(binding.ivCover, book.getCoverImagePath(), book.getTitle());

        binding.btnMoveToLibrary.setOnClickListener(v ->
                new AlertDialog.Builder(this)
                        .setTitle(R.string.dialog_move_title)
                        .setMessage(getString(R.string.dialog_move_message, book.getTitle()))
                        .setPositiveButton(R.string.dialog_move_positive, (d, w) -> {
                            Toast.makeText(this, R.string.toast_moved, Toast.LENGTH_SHORT).show();
                            viewModel.moveToLibrary();
                        })
                        .setNegativeButton(R.string.cancel, null)
                        .show());

        binding.btnMoveToWishlist.setOnClickListener(v ->
                new AlertDialog.Builder(this)
                        .setTitle(R.string.dialog_move_wishlist_title)
                        .setMessage(getString(R.string.dialog_move_wishlist_message, book.getTitle()))
                        .setPositiveButton(R.string.dialog_move_positive, (d, w) -> {
                            Toast.makeText(this, R.string.toast_moved, Toast.LENGTH_SHORT).show();
                            viewModel.moveToWishlist();
                        })
                        .setNegativeButton(R.string.cancel, null)
                        .show());

        binding.btnMarkRead.setOnClickListener(v -> viewModel.toggleRead());
    }

    /** "More by this author" row, plus the "you already have N books" banner for wishlist books. */
    private void bindMoreByAuthor(List<Book> others) {
        Book book = viewModel.getBook().getValue();
        if (book == null) return;

        int n = others == null ? 0 : others.size();
        moreAdapter.updateBooks(others);
        binding.moreSection.setVisibility(n > 0 ? View.VISIBLE : View.GONE);
        binding.tvMoreTitle.setText(getString(R.string.more_by_author, book.getFullAuthorName()));
        binding.tvMoreCount.setText(getResources().getQuantityString(R.plurals.more_by_count, n, n));

        if (book.isInWishlist() && n > 0) {
            binding.tvAuthorBanner.setText(getResources().getQuantityString(
                    R.plurals.you_have_by_author, n, n, book.getFullAuthorName()));
            binding.tvAuthorBanner.setVisibility(View.VISIBLE);
        } else {
            binding.tvAuthorBanner.setVisibility(View.GONE);
        }
    }

    /** "Notes (N)" section: one row per note (newest first), or "No notes yet". */
    private void bindNotes(List<Note> notes) {
        int n = notes == null ? 0 : notes.size();
        binding.tvNotesTitle.setText(n > 0
                ? getString(R.string.notes_title_count, n)
                : getString(R.string.notes_title));
        binding.tvNotesEmpty.setVisibility(n > 0 ? View.GONE : View.VISIBLE);
        binding.cardNotes.setVisibility(n > 0 ? View.VISIBLE : View.GONE);

        binding.notesContainer.removeAllViews();
        if (n == 0) return;
        for (Note note : notes) {
            ItemNoteBinding row = ItemNoteBinding.inflate(getLayoutInflater(), binding.notesContainer, false);
            // no divider above the first row
            if (binding.notesContainer.getChildCount() == 0) row.vDivider.setVisibility(View.GONE);

            row.tvNoteText.setText(note.getText());
            // a quote: quote mark and italic text; INVISIBLE (not GONE) keeps all texts aligned
            row.tvQuoteMark.setVisibility(note.isQuote() ? View.VISIBLE : View.INVISIBLE);
            row.tvNoteText.setTypeface(null, note.isQuote() ? Typeface.ITALIC : Typeface.NORMAL);

            String date = BookDates.formatInstant(note.getCreatedAt());
            row.tvNoteMeta.setText(note.getPage() > 0
                    ? getString(R.string.note_meta, getString(R.string.note_page, note.getPage()), date)
                    : date);
            row.getRoot().setOnClickListener(v -> NoteSheet.showEdit(getSupportFragmentManager(), note));
            binding.notesContainer.addView(row.getRoot());
        }
    }

    private void addInfoRow(String label, String value) {
        addInfoRow(label, value, null);
    }

    /** onClick != null makes the row tappable (value in the accent colour with a small calendar icon). */
    private void addInfoRow(String label, String value, Runnable onClick) {
        ItemInfoRowBinding row = ItemInfoRowBinding.inflate(getLayoutInflater(), binding.infoContainer, false);
        row.tvLabel.setText(label);
        row.tvValue.setText(value);
        // no divider above the first row
        if (binding.infoContainer.getChildCount() == 0) row.vDivider.setVisibility(View.GONE);

        if (onClick != null) {
            row.tvValue.setTextColor(ContextCompat.getColor(this, R.color.primary));
            row.tvValue.setCompoundDrawablesRelativeWithIntrinsicBounds(R.drawable.ic_calendar, 0, 0, 0);
            row.tvValue.setCompoundDrawablePadding(
                    (int) (6 * getResources().getDisplayMetrics().density));
            row.tvValue.setCompoundDrawableTintList(ColorStateList.valueOf(
                    ContextCompat.getColor(this, R.color.primary)));
            row.getRoot().setOnClickListener(v -> onClick.run());
        }
        binding.infoContainer.addView(row.getRoot());
    }

    private void pickReadDate(Book book) {
        long selection = book.getReadDate() > 0 ? book.getReadDate() : BookDates.todayUtc();
        MaterialDatePicker<Long> picker = MaterialDatePicker.Builder.datePicker()
                .setTitleText(R.string.info_read_on)
                .setSelection(selection)
                .build();
        picker.addOnPositiveButtonClickListener(selected -> viewModel.setReadDate(selected));
        picker.show(getSupportFragmentManager(), "read_date");
    }

    private void showDeleteDialog(Book book) {
        new AlertDialog.Builder(this)
                .setTitle(R.string.dialog_delete_title)
                .setMessage(getString(R.string.dialog_delete_message, book.getTitle()))
                .setPositiveButton(R.string.dialog_delete_positive, (d, w) -> {
                    Toast.makeText(this, R.string.toast_deleted, Toast.LENGTH_SHORT).show();
                    viewModel.deleteBook();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }
}