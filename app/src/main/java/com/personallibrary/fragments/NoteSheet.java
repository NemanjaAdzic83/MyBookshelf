package com.personallibrary.fragments;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.FragmentManager;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.personallibrary.R;
import com.personallibrary.databinding.SheetNoteBinding;
import com.personallibrary.models.Note;
import com.personallibrary.utils.NoteInput;
import com.personallibrary.viewmodel.BookDetailViewModel;

/**
 * Window from the bottom for adding or editing one note of the book shown in BookDetailActivity.
 * A fragment (not a plain dialog), so it survives a screen rotation together with the typed text.
 * Saving and deleting go through the activity's BookDetailViewModel.
 *
 * While there are unsaved changes the window cannot be closed by swiping down, tapping outside or Back:
 * only Cancel or Save close it, so a note is never lost by accident.
 */
public class NoteSheet extends BottomSheetDialogFragment {

    private static final String TAG = "note_sheet";
    private static final String ARG_BOOK_ID = "book_id";
    private static final String ARG_NOTE_ID = "note_id";
    private static final String ARG_TEXT = "text";
    private static final String ARG_PAGE = "page";
    private static final String ARG_QUOTE = "quote";
    private static final String ARG_CREATED_AT = "created_at";

    private SheetNoteBinding binding;
    private BookDetailViewModel viewModel;

    /** Opens an empty window for a new note of the book. */
    public static void showNew(FragmentManager fm, int bookId) {
        Bundle args = new Bundle();
        args.putInt(ARG_BOOK_ID, bookId);
        show(fm, args);
    }

    /** Opens the window filled with an existing note. */
    public static void showEdit(FragmentManager fm, Note note) {
        Bundle args = new Bundle();
        args.putInt(ARG_BOOK_ID, note.getBookId());
        args.putInt(ARG_NOTE_ID, note.getId());
        args.putString(ARG_TEXT, note.getText());
        args.putInt(ARG_PAGE, note.getPage());
        args.putBoolean(ARG_QUOTE, note.isQuote());
        args.putLong(ARG_CREATED_AT, note.getCreatedAt());
        show(fm, args);
    }

    private static void show(FragmentManager fm, Bundle args) {
        if (fm.findFragmentByTag(TAG) != null) return;   // a quick double tap must not open two windows
        NoteSheet sheet = new NoteSheet();
        sheet.setArguments(args);
        sheet.show(fm, TAG);
    }

    private boolean isEditing() {
        return requireArguments().getInt(ARG_NOTE_ID, 0) != 0;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = SheetNoteBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        // the same ViewModel the activity uses: after save/delete the list on the screen reloads by itself
        viewModel = new ViewModelProvider(requireActivity()).get(BookDetailViewModel.class);
        Bundle args = requireArguments();

        binding.tvSheetTitle.setText(isEditing() ? R.string.note_edit : R.string.note_new);
        binding.btnNoteDelete.setVisibility(isEditing() ? View.VISIBLE : View.GONE);

        // after a rotation the fields restore what was typed; fill them only the first time
        if (savedInstanceState == null) {
            binding.etNoteText.setText(args.getString(ARG_TEXT, ""));
            int page = args.getInt(ARG_PAGE, 0);
            binding.etNotePage.setText(page > 0 ? String.valueOf(page) : "");
            binding.swQuote.setChecked(args.getBoolean(ARG_QUOTE, false));
        }

        TextWatcher watcher = new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable s) {
                binding.tilNoteText.setError(null);
                binding.tilNotePage.setError(null);
                updateCancelable();
            }
        };
        binding.etNoteText.addTextChangedListener(watcher);
        binding.etNotePage.addTextChangedListener(watcher);
        binding.swQuote.setOnCheckedChangeListener((b, checked) -> updateCancelable());
        updateCancelable();

        binding.btnNoteCancel.setOnClickListener(v -> dismiss());
        binding.btnNoteSave.setOnClickListener(v -> save());
        binding.btnNoteDelete.setOnClickListener(v -> confirmDelete());

        if (!isEditing()) binding.etNoteText.requestFocus();
    }

    @Override
    public void onStart() {
        super.onStart();
        BottomSheetDialog dialog = (BottomSheetDialog) getDialog();
        if (dialog == null) return;
        // whole window visible at once (no half-open state), and it moves up above the keyboard
        dialog.getBehavior().setState(BottomSheetBehavior.STATE_EXPANDED);
        dialog.getBehavior().setSkipCollapsed(true);
        if (dialog.getWindow() != null) {
            int keyboard = isEditing()
                    ? WindowManager.LayoutParams.SOFT_INPUT_STATE_HIDDEN
                    : WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE;
            dialog.getWindow().setSoftInputMode(keyboard | WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        }
    }

    /** Closing by swipe / outside tap / Back is allowed only while nothing differs from what was opened. */
    private void updateCancelable() {
        Bundle args = requireArguments();
        String original = args.getString(ARG_TEXT, "");
        int originalPage = args.getInt(ARG_PAGE, 0);
        String typedPage = String.valueOf(binding.etNotePage.getText()).trim();
        boolean changed = !String.valueOf(binding.etNoteText.getText()).equals(original)
                || !typedPage.equals(originalPage > 0 ? String.valueOf(originalPage) : "")
                || binding.swQuote.isChecked() != args.getBoolean(ARG_QUOTE, false);
        setCancelable(!changed);
    }

    private void save() {
        String text = NoteInput.cleanText(String.valueOf(binding.etNoteText.getText()));
        int page = NoteInput.parsePage(String.valueOf(binding.etNotePage.getText()));
        if (text == null) {
            binding.tilNoteText.setError(getString(R.string.note_error_text));
            return;
        }
        if (page == NoteInput.PAGE_INVALID) {
            binding.tilNotePage.setError(getString(R.string.note_error_page));
            return;
        }
        // dismiss() closes the window a moment later: a fast second tap must not insert the note twice
        binding.btnNoteSave.setEnabled(false);

        Bundle args = requireArguments();
        Note note = new Note();
        note.setId(args.getInt(ARG_NOTE_ID, 0));
        note.setBookId(args.getInt(ARG_BOOK_ID));
        note.setText(text);
        note.setPage(page);
        note.setQuote(binding.swQuote.isChecked());
        // a new note gets "now"; an edited one keeps the moment it was written
        note.setCreatedAt(isEditing() ? args.getLong(ARG_CREATED_AT) : System.currentTimeMillis());

        viewModel.saveNote(note);
        dismiss();
    }

    private void confirmDelete() {
        new AlertDialog.Builder(requireContext())
                .setTitle(R.string.note_delete_title)
                .setMessage(R.string.note_delete_message)
                .setPositiveButton(R.string.dialog_delete_positive, (d, w) -> {
                    Bundle args = requireArguments();
                    Note note = new Note();
                    note.setId(args.getInt(ARG_NOTE_ID));
                    note.setBookId(args.getInt(ARG_BOOK_ID));
                    note.setText(args.getString(ARG_TEXT, ""));
                    viewModel.deleteNote(note);   // Room deletes by primary key (id)
                    dismiss();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
