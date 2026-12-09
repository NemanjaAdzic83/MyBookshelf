package com.personallibrary.fragments;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.FragmentManager;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.personallibrary.activities.BookDetailActivity;
import com.personallibrary.adapters.BookListAdapter;
import com.personallibrary.databinding.SheetDayBooksBinding;
import com.personallibrary.models.Book;
import com.personallibrary.utils.BookDates;
import com.personallibrary.viewmodel.CalendarViewModel;

import java.util.Calendar;
import java.util.List;
import java.util.TimeZone;

/**
 * Books of one calendar day, for days with more than one book. Only the day travels in the
 * arguments; the books come from the activity's CalendarViewModel, so after a rotation or a
 * reload the list is current (and the sheet closes if the day has no books any more).
 */
public class DayBooksSheet extends BottomSheetDialogFragment {

    private static final String TAG = "DayBooksSheet";
    private static final String ARG_DAY_UTC = "day_utc";

    private SheetDayBooksBinding binding;

    /** dayUtcMillis = the day as midnight UTC, like book dates. */
    public static void show(FragmentManager fm, long dayUtcMillis) {
        if (fm.findFragmentByTag(TAG) != null) return;   // a quick double tap must not open two sheets
        Bundle args = new Bundle();
        args.putLong(ARG_DAY_UTC, dayUtcMillis);
        DayBooksSheet sheet = new DayBooksSheet();
        sheet.setArguments(args);
        sheet.show(fm, TAG);
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = SheetDayBooksBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        long dayUtc = requireArguments().getLong(ARG_DAY_UTC);
        binding.tvDayTitle.setText(BookDates.format(dayUtc));

        BookListAdapter adapter = new BookListAdapter(null, this::openBook);
        binding.rvDayBooks.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvDayBooks.setAdapter(adapter);

        Calendar c = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
        c.setTimeInMillis(dayUtc);
        int year = c.get(Calendar.YEAR), month = c.get(Calendar.MONTH) + 1, day = c.get(Calendar.DAY_OF_MONTH);

        CalendarViewModel viewModel = new ViewModelProvider(requireActivity()).get(CalendarViewModel.class);
        viewModel.getCalendar().observe(getViewLifecycleOwner(), calendar -> {
            List<Book> books = calendar.booksByDay(year, month).get(day);
            if (books == null || books.isEmpty()) {     // e.g. the book was deleted or its date changed
                dismiss();
                return;
            }
            adapter.updateBooks(books);
        });
    }

    @Override
    public void onStart() {
        super.onStart();
        // whole list at once, also in landscape where the sheet would open only half-way
        BottomSheetDialog dialog = (BottomSheetDialog) getDialog();
        if (dialog == null) return;
        dialog.getBehavior().setState(BottomSheetBehavior.STATE_EXPANDED);
        dialog.getBehavior().setSkipCollapsed(true);
    }

    private void openBook(Book book) {
        startActivity(new Intent(requireContext(), BookDetailActivity.class)
                .putExtra(BookDetailActivity.EXTRA_BOOK_ID, book.getId()));
        dismiss();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
